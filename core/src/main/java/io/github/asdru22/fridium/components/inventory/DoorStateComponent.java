package io.github.asdru22.fridium.components.inventory;

import io.github.asdru22.fridium.ecs.Component;

import java.util.List;

/**
 * Client side, on a door's replica: the names of the players it waits for, empty when it is open, as the newest drawn
 * snapshot says.
 */
public final class DoorStateComponent implements Component {
    public List<String> waiting = List.of();
    /**
     * What the first room of the branch the door leads into holds, as content ids; null for a door that is no way into
     * a branch. Drawn with {@link #waiting} in the hover label.
     */
    public List<String> holds;
    /**
     * The hover label now on the door, to tell when it must change.
     */
    public String label;

    public boolean open() {
        return waiting.isEmpty();
    }
}
