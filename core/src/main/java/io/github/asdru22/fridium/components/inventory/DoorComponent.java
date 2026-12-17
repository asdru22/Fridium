package io.github.asdru22.fridium.components.inventory;

import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.server.route.RoomId;

import java.util.List;

/**
 * Server side, on a door: holding it takes the whole party to room {@link #to}, once nobody is
 * {@link #waiting awaited}.
 */
public final class DoorComponent implements Component {
    /**
     * The room of the run it leads to.
     */
    public final RoomId to;
    /**
     * Names of the players the door waits for, in the order the game lists them; empty when it is open.
     */
    public List<String> waiting = List.of();

    public DoorComponent(RoomId to) {
        this.to = to;
    }

    public boolean open() {
        return waiting.isEmpty();
    }
}
