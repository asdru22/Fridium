package io.github.asdru22.fridium.systems.render;

import io.github.asdru22.fridium.render.RarityLooks;
import io.github.asdru22.fridium.render.Palette;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.viewport.Viewport;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.IsoView;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.components.render.VisualComponent;
import io.github.asdru22.fridium.components.control.PlayerComponent;
import io.github.asdru22.fridium.components.net.ReplicaComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.render.ItemLabelComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.Reach;
import io.github.asdru22.fridium.ui.Pointer;

import java.util.function.BooleanSupplier;

/**
 * Client side: while the cursor is over an item lying in the world, shows its name above it. The frontmost item under
 * the cursor wins. {@link #hoveredId} tells {@link io.github.asdru22.fridium.systems.input.WorldClickSystem} which item
 * a click takes, and {@link #hovering} tells {@link io.github.asdru22.fridium.systems.input.ClientInputSystem} to leave
 * that click alone instead of attacking; both answer for the last frame, as does {@link #inReach}. Add it after {@link RenderSystem}, so the name
 * is drawn on top.
 */
public final class ItemHoverSystem implements GameSystem {
    /**
     * How the player sees the world, turned or not.
     */
    private final IsoView view;
    /**
     * Size of the name's letters in game pixels per font pixel.
     */
    private static final float TEXT_SIZE = 2f / 3;
    /**
     * Game pixels between the top of the item's body and the bottom of the name's background.
     */
    private static final float OFFSET = 2;
    /**
     * Game pixels of background around the name.
     */
    private static final float PADDING = 1;

    private final PixelKit kit;
    private final Viewport viewport;
    private final Pointer pointer;
    /**
     * Whether a screen over the game wants the mouse: items under it are not hovered.
     */
    private final BooleanSupplier mouseTaken;
    private final Vector2 screen = new Vector2();
    /**
     * The hovered item, or null: its network id, name, and where its name goes.
     */
    private String name;
    private Color nameColor = Color.WHITE;
    private int id;
    /**
     * Bottom-left corner of the name's background, and its size.
     */
    private float boxX, boxY, boxW, boxH;
    private float bestDepth;
    private boolean inReach;
    /**
     * The own hero's position, or null while there is none.
     */
    private Vector3 hero;

    public ItemHoverSystem(PixelKit kit, Viewport viewport, Pointer pointer, BooleanSupplier mouseTaken,
                           IsoView view) {
        this.view = view;
        this.kit = kit;
        this.viewport = viewport;
        this.pointer = pointer;
        this.mouseTaken = mouseTaken;
    }

    /**
     * Whether the cursor was over an item last frame, so a click there takes it and does not attack.
     */
    public boolean hovering() {
        return name != null;
    }

    /**
     * Network id of the item the cursor was over last frame, or -1.
     */
    public int hoveredId() {
        return name != null ? id : -1;
    }

    /**
     * Whether the own hero is close enough to the hovered thing for a click to take or open it.
     */
    public boolean inReach() {
        return name != null && inReach;
    }

    @Override
    public void update(World world, float delta) {
        name = null;
        if (mouseTaken.getAsBoolean()) return;
        bestDepth = Float.NEGATIVE_INFINITY;
        float scale = Iso.scale(viewport);
        hero = world.first(PlayerComponent.class)
            .flatMap(p -> p.getComponent(TransformComponent.class)).map(t -> t.pos).orElse(null);
        world.eachEntity(ItemLabelComponent.class, TransformComponent.class, (e, label, t) -> {
            var replica = e.getComponent(ReplicaComponent.class);
            if (replica.isEmpty()) return;
            // Not hovered where it is not drawn, as a door seen from behind its wall.
            var visual = e.getComponent(VisualComponent.class);
            var facing = e.getComponent(FacingComponent.class);
            if (visual.isPresent() && facing.isPresent() && !visual.get().shows(view.facing(facing.get().direction))) return;
            view.toScreen(t.pos, screen);
            if (!Iso.onBody(pointer.world.x - screen.x, pointer.world.y - screen.y)) return;
            float depth = view.depth(t.pos);
            if (depth <= bestDepth) return;
            bestDepth = depth;
            name = label.name();
            nameColor = RarityLooks.color(label.rarity());
            id = replica.get().id;
            inReach = hero != null && Reach.within(hero, t.pos, label.reach());
            boxW = kit.font().width(label.name()) * TEXT_SIZE + 2 * PADDING;
            boxH = PixelFont.HEIGHT * TEXT_SIZE + 2 * PADDING;
            boxX = Iso.snap(screen.x + Iso.SPRITE_CENTER - boxW / 2, scale);
            boxY = Iso.snap(screen.y + Iso.BODY_TOP + OFFSET, scale);
        });
        if (name == null) return;

        viewport.apply();
        var batch = kit.batch();
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        kit.rect(Palette.PANEL, 1, boxX, boxY, boxW, boxH);
        batch.setColor(nameColor);
        kit.font().draw(batch, name, boxX + PADDING, boxY + PADDING, TEXT_SIZE);
        batch.end();
        batch.setColor(Color.WHITE);
    }
}
