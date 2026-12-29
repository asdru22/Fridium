package io.github.asdru22.fridium.content.loot;

import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.content.items.TestItems;
import io.github.asdru22.fridium.progression.HeroClass;
import org.junit.jupiter.api.Test;

import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LootTableTest {
    private static final Finder ANYONE = finder(0);

    private static Finder finder(double luck) {
        return new Finder(Heroes.of(HeroClass.PALADIN), luck, LootPlace.NO_ROOM);
    }

    @Test
    void weightsDecideHowOftenEntriesDrop() {
        var table = LootTable.builder().item(1, TestItems.SPEAR).item(3, TestItems.BOW).build();
        var rng = new SplittableRandom(1);
        int bows = 0, n = 20000;
		for (int i = 0; i < n; i++) if (table.roll(rng, ANYONE).getFirst() == TestItems.BOW) bows++;
        assertEquals(0.75, bows / (double) n, 0.02);
    }

    @Test
    void weightsAreRelativeNotPercentages() {
        var small = LootTable.builder().item(1, TestItems.SPEAR).item(1, TestItems.BOOTS).item(2, TestItems.BOW).build();
        var big = LootTable.builder().item(50, TestItems.SPEAR).item(50, TestItems.BOOTS).item(100, TestItems.BOW).build();
        int n = 20000, smallBows = 0, bigBows = 0;
        var rng = new SplittableRandom(5);
        for (int i = 0; i < n; i++) {
            if (small.roll(rng, ANYONE).getFirst() == TestItems.BOW) smallBows++;
            if (big.roll(rng, ANYONE).getFirst() == TestItems.BOW) bigBows++;
        }
        assertEquals(0.5, smallBows / (double) n, 0.02);
        assertEquals(0.5, bigBows / (double) n, 0.02);
    }

    @Test
    void luckRaisesWeightOfEntriesWithQuality() {
        var table = LootTable.builder().item(1, TestItems.SPEAR).item(1, 1, TestItems.BOW).build();
        int n = 20000, plain = 0, lucky = 0;
        var rng = new SplittableRandom(7);
        for (int i = 0; i < n; i++) {
            if (table.roll(rng, ANYONE).getFirst() == TestItems.BOW) plain++;
            if (table.roll(rng, finder(2)).getFirst() == TestItems.BOW) lucky++;
        }
        assertEquals(0.5, plain / (double) n, 0.02);
        assertEquals(0.75, lucky / (double) n, 0.02);
    }

    @Test
    void nestedTableIsRolledThroughItsOwnWeights() {
        var inner = LootTable.builder().item(1, TestItems.BOOTS).build();
        var table = LootTable.builder().item(1, TestItems.SPEAR).table(2, inner).nothing(1).build();
        var rng = new SplittableRandom(2);
        int boots = 0, spears = 0, nothing = 0, n = 20000;
        for (int i = 0; i < n; i++) {
            var drop = table.roll(rng, ANYONE);
            if (drop.isEmpty()) nothing++;
			else if (drop.getFirst() == TestItems.BOOTS) boots++;
            else spears++;
        }
        assertEquals(0.5, boots / (double) n, 0.02);
        assertEquals(0.25, spears / (double) n, 0.02);
        assertEquals(0.25, nothing / (double) n, 0.02);
    }

    @Test
    void rollsPickSeveralEntries() {
        var table = LootTable.builder().rolls(3).item(1, TestItems.BOW).build();
        assertEquals(3, table.roll(new SplittableRandom(3), ANYONE).size());
    }

    @Test
    void badTablesAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> LootTable.builder().build());
        assertThrows(IllegalArgumentException.class, () -> LootTable.builder().item(0, TestItems.BOW).build());
        assertThrows(IllegalArgumentException.class, () -> LootTable.builder().rolls(0).item(1, TestItems.BOW).build());
    }
}
