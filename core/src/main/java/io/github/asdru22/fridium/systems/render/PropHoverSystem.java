package io.github.asdru22.fridium.systems.render;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.viewport.Viewport;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.IsoView;
import io.github.asdru22.fridium.components.control.PlayerComponent;
import io.github.asdru22.fridium.components.net.ReplicaComponent;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.render.DrawDepthComponent;
import io.github.asdru22.fridium.components.render.HoldToUseComponent;
import io.github.asdru22.fridium.components.render.HoverTargetComponent;
import io.github.asdru22.fridium.components.render.ItemLabelComponent;
import io.github.asdru22.fridium.components.render.VisualComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.Reach;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.render.RarityLooks;
import io.github.asdru22.fridium.ui.FrontmostHover;
import io.github.asdru22.fridium.ui.Pointer;

import java.util.Optional;
import java.util.function.BooleanSupplier;

/**
 * Client side: finds the thing in the world the cursor is over (a {@link HoverTargetComponent}: item, coins, door, chest,
 * grave) and, if it has an {@link ItemLabelComponent}, shows its name above it. The frontmost one under the cursor wins,
 * but one that a click acts on wins over a name-only one (no reach, such as coins), which is never reported as hovered.
 * {@link #hoveredId} tells {@link io.github.asdru22.fridium.systems.input.WorldClickSystem} which thing a click takes,
 * and {@link #hovering} tells {@link io.github.asdru22.fridium.systems.input.ClientInputSystem} to leave that click
 * alone instead of attacking; both answer for the last frame, as does {@link #inReach}. Add it after
 * {@link RenderSystem}, so the name is drawn on top.
 */
public final class PropHoverSystem implements GameSystem {
    /**
     * How the player sees the world, turned or not.
     */
    private final IsoView view;
    /**
     * Size of the name's letters in game pixels per font pixel, before {@link Iso#textSize}.
     */
    private static final float TEXT_SIZE = 2f / 3;
    /**
     * Game pixels between the top of the item's body and the bottom of the name's background.
     */
    private static final float OFFSET = 2;
    /**
     * Game pixels of background around the name, and from its bottom up to the baseline, which descenders reach into.
     */
    private static final float PADDING = 1, DROP = 2;

    private final PixelKit kit;
    private final Viewport viewport;
    private final FrontmostHover hover;
    /**
     * Whether a screen over the game wants the mouse: items under it are not hovered.
     */
    private final BooleanSupplier mouseTaken;
    /**
     * The hovered thing, if any: its network id, its name (null for one with no label), and where the name goes.
     */
    private boolean hovered;
    private String name;
    private Color nameColor = Color.WHITE;
    private int id;
    /**
     * Bottom-left corner of the name's background, and its size.
     */
    private float boxX, boxY, boxW, boxH;
    private boolean inReach;
    /**
     * The cursor of the hovered thing if it works by holding rather than clicking, such as a door
     * ({@link HoldToUseComponent}), else null.
     */
    private AtlasRegion heldCursor;
    /**
     * Whether a click acts on the hovered thing.
     */
    private boolean clickable;
    /**
     * The own hero's position, or null while there is none.
     */
    private Vector3 hero;

    public PropHoverSystem(PixelKit kit, Viewport viewport, Pointer pointer, BooleanSupplier mouseTaken,
                           IsoView view) {
        this.view = view;
        this.kit = kit;
        this.viewport = viewport;
        hover = new FrontmostHover(pointer, view);
        this.mouseTaken = mouseTaken;
    }

    /**
     * Whether the cursor was over an item last frame, so a click there takes it and does not attack.
     */
    public boolean hovering() {
        return hovered && clickable;
    }

    /**
     * Network id of the item the cursor was over last frame, or -1.
     */
    public int hoveredId() {
        return hovering() ? id : -1;
    }

    /**
     * Whether the own hero is close enough to the hovered thing for a click to take or open it.
     */
    public boolean inReach() {
        return hovering() && inReach;
    }

    /**
     * Network id of the thing that works by holding, such as a door or a grave, the cursor was over last frame, or -1.
     */
    public int hoveredHeld() {
        return hovering() && heldCursor != null ? id : -1;
    }

    /**
     * The cursor of the thing that works by holding, such as a door or a grave, the cursor was over last frame with
     * the own hero close enough to hold it; empty otherwise.
     */
    public Optional<AtlasRegion> heldInReach() {
        return inReach() ? Optional.ofNullable(heldCursor) : Optional.empty();
    }

    @Override
    public void update(World world, float delta) {
        hovered = false;
        name = null;
        if (mouseTaken.getAsBoolean()) return;
        hover.reset();
        float scale = Iso.scale(viewport);
        hero = world.firstWith(PlayerComponent.class, TransformComponent.class).map(t -> t.pos).orElse(null);
        hoverOver(world, scale, true);
        // Name-only things, such as coins, never hide one a click acts on.
        if (!hovered) hoverOver(world, scale, false);
        if (name == null) return;

        viewport.apply();
        var batch = kit.batch();
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        kit.rect(Palette.PANEL, 1, boxX, boxY, boxW, boxH);
        batch.setColor(nameColor);
        kit.font().draw(batch, name, boxX + PADDING, boxY + DROP, Iso.textSize(TEXT_SIZE, scale));
        batch.end();
        batch.setColor(Color.WHITE);
    }

    /**
     * Picks the frontmost thing under the cursor among those a click acts on, or among the name-only ones.
     */
    private void hoverOver(World world, float scale, boolean clickableOnes) {
        world.eachEntity(HoverTargetComponent.class, TransformComponent.class, (e, target, t) -> {
            if ((target.reach() != null) != clickableOnes) return;
            var replica = e.getComponent(ReplicaComponent.class);
            if (replica.isEmpty()) return;
            // Not hovered where it is not drawn, as a door seen from behind its wall.
            var visual = e.getComponent(VisualComponent.class);
            var facing = e.getComponent(FacingComponent.class);
            if (visual.isPresent() && facing.isPresent() && !visual.get().shows(view.facing(facing.get().direction))) return;
            // Ranked by the depth it was drawn at, so an item drawn in front of a door wins over the door.
            var drawn = e.getComponent(DrawDepthComponent.class);
            if (!(drawn.isPresent() ? hover.offer(t.pos, drawn.get().depth) : hover.offer(t.pos))) return;
            var screen = hover.screen();
            var label = e.getComponent(ItemLabelComponent.class).orElse(null);
            hovered = true;
            name = label == null ? null : label.name();
            id = replica.get().id;
            clickable = clickableOnes;
            heldCursor = e.getComponent(HoldToUseComponent.class).map(HoldToUseComponent::cursor).orElse(null);
            inReach = clickableOnes && hero != null && Reach.within(hero, t.pos, target.reach());
            if (label == null) return;
            nameColor = RarityLooks.color(label.rarity());
            float textSize = Iso.textSize(TEXT_SIZE, scale);
            boxW = kit.font().width(label.name()) * textSize + 2 * PADDING;
            boxH = PixelFont.HEIGHT * textSize + DROP + PADDING;
            boxX = Iso.snap(screen.x + Iso.SPRITE_CENTER - boxW / 2, scale);
            boxY = Iso.snap(screen.y + Iso.BODY_TOP + OFFSET, scale);
        });
    }
}
