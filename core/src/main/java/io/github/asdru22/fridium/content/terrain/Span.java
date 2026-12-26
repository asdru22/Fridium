package io.github.asdru22.fridium.content.terrain;

import java.util.SplittableRandom;

/**
 * A whole number that is rolled, {@code min} to {@code max}, both included and every one as likely.
 */
public record Span(int min, int max) {
    public Span {
        if (min < 0 || max < min) throw new IllegalArgumentException("span of " + min + ".." + max);
    }

    /**
     * This span with both ends {@code by} times as high, rounded.
     */
    Span scaled(double by) {
        return new Span((int) Math.round(min * by), (int) Math.round(max * by));
    }

    public int roll(SplittableRandom rng) {
        return rng.nextInt(min, max + 1);
    }
}
