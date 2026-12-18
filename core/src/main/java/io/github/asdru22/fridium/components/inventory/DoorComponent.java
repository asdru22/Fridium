package io.github.asdru22.fridium.components.inventory;

import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.entities.DoorLook;
import io.github.asdru22.fridium.server.route.Contents;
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
     * How it looks, as its exit's way says; sent as the replica's look ({@code EntityState.look}).
     */
    public final DoorLook look;
    /**
     * What the first room of the branch it leads into holds, so its label tells; null for a door that is no way into
     * a branch.
     */
    public final Contents holds;
    /**
     * Names of the players the door waits for, in the order the game lists them; empty when it is open.
     */
    public List<String> waiting = List.of();
    /**
     * Whether holding it ever takes the party through: false for an entrance, which only marks where heroes arrive.
     */
    public final boolean opens;

    public DoorComponent(RoomId to, DoorLook look, Contents holds, boolean opens) {
        this.to = to;
        this.look = look;
        this.holds = holds;
        this.opens = opens;
    }

    public DoorComponent(RoomId to, DoorLook look) {
        this(to, look, null, true);
    }

    public boolean open() {
        return opens && waiting.isEmpty();
    }
}
