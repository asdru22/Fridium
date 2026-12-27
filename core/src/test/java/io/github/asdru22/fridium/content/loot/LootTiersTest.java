package io.github.asdru22.fridium.content.loot;

import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.content.items.Items;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.net.HeroClass;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

class LootTiersTest {
    /**
     * A merchant's stock for the largest party: 2 items a player plus 1.
     */
    private static final int LARGEST_STOCK = 9;

    @Test
    void everyItemIsInExactlyOneTier() {
        var tiers = new HashMap<ItemDef, Integer>();
        for (var tier : LootTiers.ALL) for (var item : tier.items()) tiers.merge(item, 1, Integer::sum);
        for (var item : Items.all()) assertEquals(1, tiers.getOrDefault(item, 0), item.id());
        assertEquals(Items.all().size(), tiers.size());
    }

    @Test
    void everyTierFillsTheLargestStockAndSuitsEveryHero() {
        for (var tier : LootTiers.ALL) {
            assertTrue(tier.items().size() >= LARGEST_STOCK, "tier " + tier.fromDepth());
            for (var heroClass : HeroClass.values())
                assertTrue(tier.items().stream().anyMatch(item -> item.type().slot() == EquipSlot.WEAPON
                    && Heroes.of(heroClass).canUse(item.type())), tier.fromDepth() + " " + heroClass);
        }
    }

    @Test
    void mobsDropOnlyItemsOfTheirTier() {
        for (var tier : LootTiers.ALL)
            assertTrue(tier.items().containsAll(tier.mobs().items()), "tier " + tier.fromDepth());
    }

    @Test
    void depthPicksTheTier() {
        assertSame(LootTiers.FIRST, LootTiers.of(1));
        assertSame(LootTiers.FIRST, LootTiers.of(3));
        assertSame(LootTiers.SECOND, LootTiers.of(4));
        assertSame(LootTiers.SECOND, LootTiers.of(7));
        assertSame(LootTiers.THIRD, LootTiers.of(8));
        assertSame(LootTiers.THIRD, LootTiers.of(100));
        assertThrows(IllegalArgumentException.class, () -> LootTiers.of(0));
    }

    @Test
    void aBossGivesTheNextTierThenBetterOddsOfTheLast() {
        assertEquals(LootTiers.SECOND.items(), LootTiers.bossChest(1).items());
        assertEquals(LootTiers.THIRD.items(), LootTiers.bossChest(4).items());
        assertEquals(java.util.Set.copyOf(LootTiers.THIRD.items()), java.util.Set.copyOf(LootTiers.bossChest(8).items()));
        assertTrue(legendaries(LootTiers.bossChest(8)) > 1.3 * legendaries(LootTiers.bossChest(4)));
        assertThrows(IllegalArgumentException.class, () -> LootTiers.bossChest(0));
    }

    @Test
    void aChestGivesOneItemABosssTwoOrThreePastTheLastTier() {
        var rng = new SplittableRandom(1);
        for (var tier : LootTiers.ALL) for (int i = 0; i < 100; i++) assertEquals(1, tier.chest().roll(rng).size());
        for (int i = 0; i < 100; i++) {
            assertEquals(2, LootTiers.bossChest(1).roll(rng).size());
            assertEquals(2, LootTiers.bossChest(4).roll(rng).size());
            assertEquals(3, LootTiers.bossChest(8).roll(rng).size());
        }
    }

    @Test
    void aMobDropsSomethingEightTimesInAHundred() {
        var rng = new SplittableRandom(1);
        for (var tier : LootTiers.ALL) {
            int found = 0;
            for (int i = 0; i < 20_000; i++) found += tier.mobs().roll(rng).size();
            assertEquals(0.08, found / 20_000.0, 0.01, "tier " + tier.fromDepth());
        }
    }

    @Test
    void theDefaultChestIsOfTheFirstTier() {
        assertSame(LootTiers.FIRST.chest(), LootTables.get(LootTables.CHEST_ID));
    }

    private static long legendaries(LootTable table) {
        var rng = new SplittableRandom(1);
        long found = 0;
        for (int i = 0; i < 5_000; i++)
            found += table.roll(rng).stream().filter(item -> item.rarity().value >= 100).count();
        return found;
    }
}
