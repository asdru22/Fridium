package io.github.asdru22.fridium.systems.input;

import io.github.asdru22.fridium.client.Action;
import io.github.asdru22.fridium.client.Controls;
import io.github.asdru22.fridium.client.GameClient;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Protocol;

import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;

/**
 * Client side: {@link Action#ATTACK} (left click) on a thing in the world, such as an item lying there, a chest or an NPC, sends a
 * {@link Protocol.Interact} for the server to take the item, open the chest or open the NPC's window. Items are never picked up by walking
 * over them. What is under the cursor comes from {@link io.github.asdru22.fridium.systems.render.hud.PropHoverSystem}
 * as of the last frame, which is what the player saw when clicking. Add it before {@link ClientInputSystem}, which
 * leaves such a click alone instead of attacking.
 */
public final class WorldClickSystem implements GameSystem {
    private final Controls controls;
    private final GameClient client;
    /**
     * Network id of the thing under the cursor, or -1.
     */
    private final IntSupplier hovered;
    /**
     * Whether a screen over the game takes the mouse.
     */
    private final BooleanSupplier mouseTaken;
    private final Protocol.Interact interact = new Protocol.Interact();

    public WorldClickSystem(Controls controls, GameClient client, IntSupplier hovered, BooleanSupplier mouseTaken) {
        this.controls = controls;
        this.client = client;
        this.hovered = hovered;
        this.mouseTaken = mouseTaken;
    }

    @Override
    public void update(World world, float delta) {
        if (!controls.justPressed(Action.ATTACK) || mouseTaken.getAsBoolean()) return;
        int id = hovered.getAsInt();
        if (id < 0) return;
        interact.id = id;
        client.send(interact);
    }
}
