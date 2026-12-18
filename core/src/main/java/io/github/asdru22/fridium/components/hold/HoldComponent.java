package io.github.asdru22.fridium.components.hold;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Server side, on a hero: the thing its player holds the button on and for how long, in seconds.
 * {@link io.github.asdru22.fridium.systems.hold.HoldSystem} uses the thing once the hold lasts {@link #needed}
 * seconds; letting go, walking out of reach or holding another thing starts it over.
 */
public final class HoldComponent implements Component {
    /**
     * Network id of the thing held, or -1.
     */
    public int target = -1;
    public float seconds;
    /**
     * Seconds the thing held needs ({@link HoldableComponent#seconds}), 0 while nothing is held.
     */
    public float needed;
    /**
     * Whether the player was told this hold is refused, so they are told once each time it is.
     */
    public boolean refused;

    /**
     * Holds {@code target}, which needs {@code needed} seconds, from now on, from no time held.
     */
    public void start(int target, float needed) {
        this.target = target;
        this.needed = needed;
        seconds = 0;
        refused = false;
    }

    public void release() {
        start(-1, 0);
    }

    /**
     * How far the hold is, from 0 to 1 when the thing held is used.
     */
    public float fraction() {
        return target < 0 || needed <= 0 ? 0 : Math.min(1, seconds / needed);
    }
}
