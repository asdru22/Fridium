package io.github.asdru22.fridium.systems.input;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Buttons;
import io.github.asdru22.fridium.client.GameClient;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Protocol;

import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;

/**
 * Client side: a left click on an item lying in the world sends a {@link Protocol.PickUp} for the server to put it in
 * the bag. Items are never picked up by walking over them. Which item is under the cursor comes from
 * {@link io.github.asdru22.fridium.systems.render.ItemHoverSystem} as of the last frame, which is what the player saw
 * when clicking. Add it before {@link ClientInputSystem}, which leaves such a click alone instead of attacking.
 */
public final class ItemPickupSystem implements GameSystem {
    private final GameClient client;
    /**
     * Network id of the item under the cursor, or -1.
     */
    private final IntSupplier hovered;
    /**
     * Whether a screen over the game takes the mouse.
     */
    private final BooleanSupplier mouseTaken;
    private final Protocol.PickUp pickUp = new Protocol.PickUp();

    public ItemPickupSystem(GameClient client, IntSupplier hovered, BooleanSupplier mouseTaken) {
        this.client = client;
        this.hovered = hovered;
        this.mouseTaken = mouseTaken;
    }

    @Override
    public void update(World world, float delta) {
        if (!Gdx.input.isButtonJustPressed(Buttons.LEFT) || mouseTaken.getAsBoolean()) return;
        int id = hovered.getAsInt();
        if (id < 0) return;
        pickUp.id = id;
        client.send(pickUp);
    }
}
