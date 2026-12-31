package io.github.asdru22.fridium.components.level;

import io.github.asdru22.fridium.ecs.Component;

import java.util.List;

/**
 * Client side, on a door's replica: the names of the players it waits for, empty when it is open, as the server
 * last said at the tick being drawn.
 */
public final class DoorStateComponent implements Component {
    public List<String> waiting = List.of();

    /**
     * Whether a fight keeps it shut.
     */
    public boolean shut;

    public boolean open() {
        return waiting.isEmpty();
    }

    /**
     * Whether holding it gets nowhere now: a fight keeps it shut, or it waits for a player.
     */
    public boolean locked() {
        return shut || !open();
    }
}
