package io.github.asdru22.fridium.content.progression;

import java.util.random.RandomGenerator;

/**
 * XP a mob gives when it dies: a whole number from {@code min} to {@code max}, both included, rolled anew each time.
 */
public record XpDrop(int min, int max) {
    /**
     * Gives nothing.
     */
    public static final XpDrop NONE = new XpDrop(0, 0);

    public XpDrop {
        if (min < 0 || max < min) throw new IllegalArgumentException("Bad XP range " + min + ".." + max);
    }

    public int roll(RandomGenerator rng) {
        return rng.nextInt(min, max + 1);
    }
}
