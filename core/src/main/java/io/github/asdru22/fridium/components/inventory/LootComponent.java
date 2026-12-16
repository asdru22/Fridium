package io.github.asdru22.fridium.components.inventory;

import io.github.asdru22.fridium.content.loot.CoinDrop;
import io.github.asdru22.fridium.content.loot.LootTable;
import io.github.asdru22.fridium.ecs.Component;

/**
 * Server side, on a mob: what it drops when it dies, items and coins, rolled separately for every player so each sees
 * only their own.
 */
public final class LootComponent implements Component {
    public final LootTable table;
    public final CoinDrop coins;
    /**
     * Set once the loot is rolled, so a body that lies dying for several ticks drops it once.
     */
    public boolean dropped;

    public LootComponent(LootTable table, CoinDrop coins) {
        this.table = table;
        this.coins = coins;
    }

    /**
     * Items only, no coins.
     */
    public LootComponent(LootTable table) {
        this(table, CoinDrop.NONE);
    }
}
