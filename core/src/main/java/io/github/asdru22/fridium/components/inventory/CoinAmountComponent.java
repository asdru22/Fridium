package io.github.asdru22.fridium.components.inventory;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Client side, on the replica of a pile of coins: how many it is worth, as its hover name says.
 */
public final class CoinAmountComponent implements Component {
    /**
     * Coins in the pile; 0 until the first snapshot is read.
     */
    public int amount;
}
