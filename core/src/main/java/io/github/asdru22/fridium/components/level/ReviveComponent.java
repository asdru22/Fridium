package io.github.asdru22.fridium.components.level;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Server side, on a hero: the grave its player holds the button on and for how long, in seconds.
 * {@link io.github.asdru22.fridium.systems.level.ReviveSystem} brings the grave's hero back once the hold lasts
 * {@link io.github.asdru22.fridium.entities.Tombstone#REVIVE} seconds; letting go, walking out of reach, holding
 * another grave or taking damage starts it over.
 */
public final class ReviveComponent implements Component {
    /**
     * Network id of the grave held, or -1.
     */
    public int grave = -1;
    public float seconds;

    /**
     * Holds {@code grave} from now on, from no time held.
     */
    public void start(int grave) {
        this.grave = grave;
        seconds = 0;
    }

    public void release() {
        start(-1);
    }

    /**
     * How far the hold is, from 0 to 1 when the hero comes back.
     */
    public float fraction(float hold) {
        return grave < 0 ? 0 : Math.min(1, seconds / hold);
    }
}
