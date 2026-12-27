package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.content.items.PaladinWeapons;
import io.github.asdru22.fridium.content.loot.LootTiers;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.server.save.GameSave;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

class StockTest {
    private static List<ItemDef> items(Stock stock) {
        var items = new ArrayList<ItemDef>();
        for (int i = 0; i < stock.size(); i++) items.add(stock.item(i));
        return items;
    }

    @Test
    void everyPartyFindsTwoItemsAPlayerPlusOneAllDifferentWithOneForEachHero() {
        var classes = HeroClass.values();
        for (var tier : LootTiers.ALL) for (int players = 1; players <= 4; players++) for (int seed = 0; seed < 50; seed++) {
            var heroes = EnumSet.noneOf(HeroClass.class);
            for (int i = 0; i < players; i++) heroes.add(classes[(seed + i) % classes.length]);
            var items = items(Stock.roll(tier.items(), heroes, players, new SplittableRandom(seed)));
            assertEquals(2 * players + 1, items.size());
            assertEquals(items.size(), new HashSet<>(items).size(), "twice the same: " + items);
            for (var hero : heroes)
                assertTrue(items.stream().anyMatch(item -> Heroes.of(hero).canUse(item.type())), "none for " + hero);
        }
    }

    @Test
    void theSameSeedRollsTheSame() {
        var pool = LootTiers.FIRST.items();
        var heroes = EnumSet.of(HeroClass.MAGE);
        assertEquals(items(Stock.roll(pool, heroes, 2, new SplittableRandom(3))),
            items(Stock.roll(pool, heroes, 2, new SplittableRandom(3))));
        var rolls = new HashSet<List<ItemDef>>();
        for (int seed = 0; seed < 20; seed++) rolls.add(items(Stock.roll(pool, heroes, 2, new SplittableRandom(seed))));
        assertTrue(rolls.size() > 10);
    }

    @Test
    void aPoolTooSmallRepeatsRatherThanSellLess() {
        var stock = Stock.roll(List.of(PaladinWeapons.DULL_SWORD), EnumSet.of(HeroClass.MAGE), 1, new SplittableRandom(1));
        assertEquals(3, stock.size());
    }

    @Test
    void everythingOnSaleCostsMoreThanItSellsFor() {
        for (var tier : LootTiers.ALL) for (var item : tier.items()) {
            int price = Stock.roll(List.of(item), EnumSet.noneOf(HeroClass.class), 1, new SplittableRandom(1)).price(0);
            assertEquals(2.4 * item.value(), price, 0.5, item.id());
            assertTrue(price > item.value(), item.id());
        }
    }

    @Test
    void aBrokenSaveIsRefused() {
        var saved = new GameSave.SavedStock();
        saved.items = new String[]{PaladinWeapons.DULL_SWORD.id()};
        assertThrows(IllegalArgumentException.class, () -> Stock.restore(saved));
        saved.sold = new boolean[1];
        assertEquals(1, Stock.restore(saved).size());
        saved.items[0] = "no such item";
        assertThrows(IllegalArgumentException.class, () -> Stock.restore(saved));
    }
}
