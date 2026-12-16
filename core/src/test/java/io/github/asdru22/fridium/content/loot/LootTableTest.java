package io.github.asdru22.fridium.content.loot;

import io.github.asdru22.fridium.content.items.ArcherWeapons;
import io.github.asdru22.fridium.content.items.Boots;
import io.github.asdru22.fridium.content.items.WarriorWeapons;
import org.junit.jupiter.api.Test;

import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LootTableTest {
    @Test
    void weightsDecideHowOftenEntriesDrop() {
        var table = LootTable.builder().item(1, WarriorWeapons.SPEAR).item(3, ArcherWeapons.BOW).build();
        var rng = new SplittableRandom(1);
        int bows = 0, n = 20000;
		for (int i = 0; i < n; i++) if (table.roll(rng).getFirst() == ArcherWeapons.BOW) bows++;
        assertEquals(0.75, bows / (double) n, 0.02);
    }

    @Test
    void nestedTableIsRolledThroughItsOwnWeights() {
        var inner = LootTable.builder().item(1, Boots.LEATHER_BOOTS).build();
        var table = LootTable.builder().item(1, WarriorWeapons.SPEAR).table(2, inner).nothing(1).build();
        var rng = new SplittableRandom(2);
        int boots = 0, spears = 0, nothing = 0, n = 20000;
        for (int i = 0; i < n; i++) {
            var drop = table.roll(rng);
            if (drop.isEmpty()) nothing++;
			else if (drop.getFirst() == Boots.LEATHER_BOOTS) boots++;
            else spears++;
        }
        assertEquals(0.5, boots / (double) n, 0.02);
        assertEquals(0.25, spears / (double) n, 0.02);
        assertEquals(0.25, nothing / (double) n, 0.02);
    }

    @Test
    void rollsPickSeveralEntries() {
        var table = LootTable.builder().rolls(3).item(1, ArcherWeapons.BOW).build();
        assertEquals(3, table.roll(new SplittableRandom(3)).size());
    }

    @Test
    void badTablesAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> LootTable.builder().build());
        assertThrows(IllegalArgumentException.class, () -> LootTable.builder().item(0, ArcherWeapons.BOW).build());
        assertThrows(IllegalArgumentException.class, () -> LootTable.builder().rolls(0).item(1, ArcherWeapons.BOW).build());
    }
}
