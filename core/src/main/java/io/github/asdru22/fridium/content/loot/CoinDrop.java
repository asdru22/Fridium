package io.github.asdru22.fridium.content.loot;

import java.util.random.RandomGenerator;

/**
 * Coins a mob drops for each player when it dies: a whole number from {@code min} to {@code max}, both included,
 * rolled anew for every player, like its loot.
 */
public record CoinDrop(int min, int max) {
    /**
     * Drops nothing.
     */
    public static final CoinDrop NONE = new CoinDrop(0, 0);

    public CoinDrop {
        if (min < 0 || max < min) throw new IllegalArgumentException("Bad coin range " + min + ".." + max);
    }

    public int roll(RandomGenerator rng) {
        return rng.nextInt(min, max + 1);
    }
}
