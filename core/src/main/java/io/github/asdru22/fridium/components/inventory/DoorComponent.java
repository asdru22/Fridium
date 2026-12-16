package io.github.asdru22.fridium.components.inventory;

import io.github.asdru22.fridium.ecs.Component;

import java.util.List;

/**
 * Server side, on a door: clicking it takes the whole party to the map {@link #to} names, once nobody is
 * {@link #waiting awaited}.
 */
public final class DoorComponent implements Component {
    /**
     * Id of the map it leads to, as its marker says; the game may send the party elsewhere, such as back to a saved
     * level.
     */
    public final String to;
    /**
     * Names of the players the door waits for, in the order the game lists them; empty when it is open.
     */
    public List<String> waiting = List.of();

    public DoorComponent(String to) {
        this.to = to;
    }

    public boolean open() {
        return waiting.isEmpty();
    }
}
