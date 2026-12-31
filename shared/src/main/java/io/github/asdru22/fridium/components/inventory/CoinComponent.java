package io.github.asdru22.fridium.components.inventory;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Server side, on a pile of coins lying in the world: how many it is worth, and when a hero may take it. Coins are no
 * item: they never go in a bag or a loot table, only into a player's
 * {@link io.github.asdru22.fridium.progression.Progress}.
 */
public final class CoinComponent implements Component {
    /**
     * Grows as other piles join it ({@code CoinClumpSystem}).
     */
    public int amount;
    /**
     * Seconds until it can be taken, so it is seen dropping before a hero standing on it grabs it.
     */
    public float delay;
    /**
     * Set by the hero that took it, or as it joins another pile. Despawning waits until the system ends, so without it the same coins would be
     * taken twice in the same tick.
     */
    public boolean taken;

    public CoinComponent(int amount, float delay) {
        if (amount <= 0) throw new IllegalArgumentException("No coins in a pile of " + amount);
        this.amount = amount;
        this.delay = delay;
    }
}
