package io.github.asdru22.fridium.content.progression;

import io.github.asdru22.fridium.content.terrain.AreaSize;

/**
 * Coins a blacksmith asks for raising one item, the same for any item: only the levels it gains count, never what it is
 * or how rare. Each level has its own price, that of the depth it stands for, and several at once cost their sum, so
 * waiting neither saves nor wastes anything. Raising all a hero wears, 6 items, by the level of a depth takes about 60%
 * of the coins one player finds there. Those grow only as long as the big areas do ({@link AreaSize#FULL_FROM}), as a mob
 * drops the same at every depth, and so does this.
 */
public final class RaisePrice {
    /**
     * What level 1 would cost, which nothing is raised to, and how much more each costs than the one before.
     */
    private static final double BASE = 5.5, PER_DEPTH = 0.55;

    private RaisePrice() {
    }

    /**
     * Coins for raising an item from level {@code from}, at least 1, to level {@code to}.
     *
     * @throws IllegalArgumentException if that is no higher
     */
    public static int of(int from, int to) {
        if (from < 1 || to <= from) throw new IllegalArgumentException("from level " + from + " to " + to);
        int price = 0;
        for (int level = from + 1; level <= to; level++) price += level(level);
        return price;
    }

    /**
     * Coins for the step up to {@code level}.
     */
    private static int level(int level) {
        return (int) Math.round(BASE + PER_DEPTH * (Math.min(level, AreaSize.FULL_FROM) - 1));
    }
}
