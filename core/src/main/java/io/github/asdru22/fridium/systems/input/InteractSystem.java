package io.github.asdru22.fridium.systems.input;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import io.github.asdru22.fridium.client.GameClient;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Protocol;

import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;

/**
 * Client side: pressing {@link #KEY} while the cursor is over a prop in the world, such as a chest, sends a
 * {@link Protocol.Interact} for the server to act on if the hero is close enough. The prop under the cursor comes from
 * {@link io.github.asdru22.fridium.systems.render.ItemHoverSystem} as of the last frame, which is what the player saw
 * when pressing. Add it before {@link ClientInputSystem}.
 */
public final class InteractSystem implements GameSystem {
    public static final int KEY = Keys.E;

    private final GameClient client;
    /**
     * Network id of the entity under the cursor, or -1.
     */
    private final IntSupplier hovered;
    /**
     * Whether a screen over the game takes the input.
     */
    private final BooleanSupplier inputTaken;
    private final Protocol.Interact interact = new Protocol.Interact();

    public InteractSystem(GameClient client, IntSupplier hovered, BooleanSupplier inputTaken) {
        this.client = client;
        this.hovered = hovered;
        this.inputTaken = inputTaken;
    }

    @Override
    public void update(World world, float delta) {
        if (!Gdx.input.isKeyJustPressed(KEY) || inputTaken.getAsBoolean()) return;
        int id = hovered.getAsInt();
        if (id < 0) return;
        interact.id = id;
        client.send(interact);
    }
}
