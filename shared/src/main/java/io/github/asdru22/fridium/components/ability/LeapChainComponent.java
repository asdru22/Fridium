package io.github.asdru22.fridium.components.ability;

import io.github.asdru22.fridium.ecs.Component;

import java.util.HashSet;
import java.util.Set;

/**
 * Server side, on a hero who leaps: the free leaps it has now. A leap that is paid for starts a new chain, and in one
 * chain each source, such as a skill, gives at most one free leap, however often it could. So a paid leap leads to a
 * limited number of free ones.
 * {@link io.github.asdru22.fridium.systems.ability.LeapChainSystem} counts the time to use them.
 */
public final class LeapChainComponent implements Component {
    /**
     * What gave a free leap since the last paid one.
     */
    private final Set<Object> givers = new HashSet<>();
    private int free;
    /**
     * Seconds the free leaps last, and seconds left.
     */
    private float seconds, left;

    /**
     * Free leaps it can still make.
     */
    public int free() {
        return free;
    }

    /**
     * Gives one free leap, once per chain for the same {@code source}. All free leaps then last {@code seconds} from now.
     */
    public void give(Object source, float seconds) {
        if (!givers.add(source)) return;
        free++;
        this.seconds = left = seconds;
    }

    /**
     * The hero leaps: uses up a free leap, giving the ones left their full time again, or starts a new chain if it has
     * none.
     */
    public void leap() {
        if (free == 0) {
            givers.clear();
            return;
        }
        free--;
        left = seconds;
    }

    /**
     * Counts down {@code delta} seconds; the free leaps are lost when the time is over.
     */
    public void tick(float delta) {
        left -= delta;
        if (left <= 0) free = 0;
    }
}
