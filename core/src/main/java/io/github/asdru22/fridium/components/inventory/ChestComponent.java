package io.github.asdru22.fridium.components.inventory;

import com.badlogic.gdx.utils.IntSet;
import io.github.asdru22.fridium.content.loot.LootTable;
import io.github.asdru22.fridium.ecs.Component;

/**
 * Server side, on a chest: each player opens it once for their own roll of {@link #table}. An opened chest is gone for
 * that player and stays for the others.
 */
public final class ChestComponent implements Component {
    public final LootTable table;
    /**
     * Connection ids of the players that opened it.
     */
    public final IntSet openedBy = new IntSet();

    public ChestComponent(LootTable table) {
        this.table = table;
    }
}
