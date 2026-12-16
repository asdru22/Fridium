package io.github.asdru22.fridium.components.inventory;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Server side, on a hero: the door its player holds the button on and for how long, in seconds.
 * {@link io.github.asdru22.fridium.systems.inventory.DoorSystem} opens the door once the hold lasts
 * {@link io.github.asdru22.fridium.entities.Door#HOLD} seconds; letting go, walking out of reach or holding another
 * door starts it over.
 */
public final class DoorHoldComponent implements Component {
    /**
     * Network id of the door held, or -1.
     */
    public int door = -1;
    public float seconds;
    /**
     * Whether the player was told this door is not theirs to open, so they are told once per hold.
     */
    public boolean refused;

    /**
     * Holds {@code door} from now on, from no time held.
     */
    public void start(int door) {
        this.door = door;
        seconds = 0;
        refused = false;
    }

    public void release() {
        start(-1);
    }

    /**
     * How far the hold is, from 0 to 1 when the door opens.
     */
    public float fraction(float hold) {
        return door < 0 ? 0 : Math.min(1, seconds / hold);
    }
}
