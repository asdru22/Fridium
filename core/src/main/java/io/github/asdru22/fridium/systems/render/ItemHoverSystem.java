package io.github.asdru22.fridium.systems.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Buttons;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.viewport.Viewport;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.client.GameClient;
import io.github.asdru22.fridium.components.net.ReplicaComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.render.ItemLabelComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Protocol;

import java.util.function.BooleanSupplier;

/**
 * Client side: while the cursor is over an item lying in the world, shows its name above it, and a left click on it
 * sends a {@link Protocol.PickUp} for the server to put it in the bag. Items are never picked up by walking over them.
 * The frontmost item under the cursor wins. {@link #hovering} tells {@link io.github.asdru22.fridium.systems.input.ClientInputSystem}
 * to leave that click alone instead of attacking; it is the answer of the last frame, which is what the player saw when
 * clicking. Add it after {@link RenderSystem}, so the name is drawn on top.
 */
public final class ItemHoverSystem implements GameSystem {
    /**
     * Size of the name's letters in game pixels per font pixel.
     */
    private static final float TEXT_SIZE = 1f;
    /**
     * Game pixels between the top of the item's body and the bottom of its name.
     */
    private static final float OFFSET = 2;

    private final PixelKit kit;
    private final Viewport viewport;
    private final GameClient client;
    /**
     * Whether a screen over the game wants the mouse: items under it are not hovered.
     */
    private final BooleanSupplier mouseTaken;
    private final Protocol.PickUp pickUp = new Protocol.PickUp();
    private final Vector3 cursor = new Vector3();
    private final Vector2 screen = new Vector2();
    /**
     * The hovered item, or null: its network id, name, and where its name goes.
     */
    private String name;
    private int id;
    private float nameX, nameY;
    private float bestDepth;

    public ItemHoverSystem(PixelKit kit, Viewport viewport, GameClient client, BooleanSupplier mouseTaken) {
        this.kit = kit;
        this.viewport = viewport;
        this.client = client;
        this.mouseTaken = mouseTaken;
    }

    /**
     * Whether the cursor was over an item last frame, so a click there takes it and does not attack.
     */
    public boolean hovering() {
        return name != null;
    }

    @Override
    public void update(World world, float delta) {
        if (name != null && Gdx.input.isButtonJustPressed(Buttons.LEFT) && !mouseTaken.getAsBoolean()) {
            pickUp.id = id;
            client.send(pickUp);
        }

        name = null;
        if (mouseTaken.getAsBoolean()) return;
        viewport.unproject(cursor.set(Gdx.input.getX(), Gdx.input.getY(), 0));
        bestDepth = Float.NEGATIVE_INFINITY;
        float scale = Iso.scale(viewport);
        world.eachEntity(ItemLabelComponent.class, TransformComponent.class, (e, label, t) -> {
            var replica = e.getComponent(ReplicaComponent.class);
            if (replica.isEmpty()) return;
            Iso.toScreen(t.pos, screen);
            if (!Iso.onBody(cursor.x - screen.x, cursor.y - screen.y)) return;
            float depth = Iso.depth(t.pos);
            if (depth <= bestDepth) return;
            bestDepth = depth;
            name = label.name();
            id = replica.get().id;
            nameX = Iso.snap(screen.x + Iso.SPRITE_CENTER - kit.font().width(label.name()) * TEXT_SIZE / 2, scale);
            nameY = Iso.snap(screen.y + Iso.BODY_TOP + OFFSET, scale);
        });
        if (name == null) return;

        viewport.apply();
        var batch = kit.batch();
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        kit.text(name, nameX, nameY, TEXT_SIZE, Color.WHITE, 1);
        batch.end();
        batch.setColor(Color.WHITE);
    }
}
