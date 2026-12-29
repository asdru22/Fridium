package io.github.asdru22.fridium.components.inventory;

import com.badlogic.gdx.utils.IntSet;
import io.github.asdru22.fridium.content.level.Marker;
import io.github.asdru22.fridium.content.loot.LootTable;
import io.github.asdru22.fridium.ecs.Component;

import java.util.Set;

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

    /**
     * The mob markers whose mobs keep it shut while they live: those of the level's bosses
     * ({@link io.github.asdru22.fridium.level.BossMarkers}), whose prize it is; empty where there is none.
     */
    public final Set<Marker> keepers;
    /**
     * Whether a mob of {@link #keepers} lives, as {@link io.github.asdru22.fridium.systems.level.DoorLockSystem} saw it
     * this tick: nobody sees or opens it then. Shut until that system looked.
     */
    public boolean shut;

    public ChestComponent(LootTable table, Set<Marker> keepers) {
        this.table = table;
        this.keepers = Set.copyOf(keepers);
        shut = !keepers.isEmpty();
    }
}
