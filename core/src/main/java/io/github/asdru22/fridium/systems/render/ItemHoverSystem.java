package io.github.asdru22.fridium.systems.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.viewport.Viewport;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.IsoView;
import io.github.asdru22.fridium.components.net.ReplicaComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.render.ItemLabelComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

import java.util.function.BooleanSupplier;

/**
 * Client side: while the cursor is over an item lying in the world, shows its name above it. The frontmost item under
 * the cursor wins. {@link #hoveredId} tells {@link io.github.asdru22.fridium.systems.input.WorldClickSystem} which item
 * a click takes, and {@link #hovering} tells {@link io.github.asdru22.fridium.systems.input.ClientInputSystem} to leave
 * that click alone instead of attacking; both answer for the last frame. Add it after {@link RenderSystem}, so the name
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
    /**
     * Whether a screen over the game wants the mouse: items under it are not hovered.
     */
    private final BooleanSupplier mouseTaken;
    private final Vector3 cursor = new Vector3();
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

    public ItemHoverSystem(PixelKit kit, Viewport viewport, BooleanSupplier mouseTaken, IsoView view) {
        this.view = view;
        this.kit = kit;
        this.viewport = viewport;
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

    @Override
    public void update(World world, float delta) {
        name = null;
        if (mouseTaken.getAsBoolean()) return;
        viewport.unproject(cursor.set(Gdx.input.getX(), Gdx.input.getY(), 0));
        bestDepth = Float.NEGATIVE_INFINITY;
        float scale = Iso.scale(viewport);
        world.eachEntity(ItemLabelComponent.class, TransformComponent.class, (e, label, t) -> {
            var replica = e.getComponent(ReplicaComponent.class);
            if (replica.isEmpty()) return;
            view.toScreen(t.pos, screen);
            if (!Iso.onBody(cursor.x - screen.x, cursor.y - screen.y)) return;
            float depth = view.depth(t.pos);
            if (depth <= bestDepth) return;
            bestDepth = depth;
            name = label.name();
            nameColor = RarityLooks.color(label.rarity());
            id = replica.get().id;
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
