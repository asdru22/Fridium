package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.content.items.Items;
import io.github.asdru22.fridium.content.items.PaladinWeapons;
import io.github.asdru22.fridium.content.loot.LootPlace;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.items.Rarity;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.server.save.GameSave;
import io.github.asdru22.fridium.server.save.SavedItem;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

class StockTest {
    private static final LootPlace EARLY = new LootPlace(3, Rarity.EPIC), DEEP = new LootPlace(9, Rarity.LEGENDARY);

    private static List<ItemInstance> items(Stock stock) {
        var items = new ArrayList<ItemInstance>();
        for (int i = 0; i < stock.size(); i++) items.add(stock.item(i));
        return items;
    }

    @Test
    void everyPartyFindsTwoItemsAPlayerPlusOneAllDifferentWithOneForEachHero() {
        var classes = HeroClass.values();
        for (var place : List.of(EARLY, DEEP)) for (int players = 1; players <= 4; players++) for (int seed = 0; seed < 50; seed++) {
            var heroes = EnumSet.noneOf(HeroClass.class);
            for (int i = 0; i < players; i++) heroes.add(classes[(seed + i) % classes.length]);
            var items = items(Stock.roll(Items.all(), place, heroes, players, new SplittableRandom(seed)));
            assertEquals(2 * players + 1, items.size());
            assertEquals(items.size(), new HashSet<>(items).size(), "twice the same: " + items);
            for (var item : items) {
                assertEquals(ItemInstance.plain(item.def(), place.level()), item);
                assertTrue(place.allows(item.def().rarity()), item.toString());
            }
            for (var hero : heroes)
                assertTrue(items.stream().anyMatch(item -> item.def().suits(Heroes.of(hero))), "none for " + hero);
        }
    }

    @Test
    void theSameSeedRollsTheSame() {
        var pool = Items.all();
        var heroes = EnumSet.of(HeroClass.MAGE);
        assertEquals(items(Stock.roll(pool, EARLY, heroes, 2, new SplittableRandom(3))),
            items(Stock.roll(pool, EARLY, heroes, 2, new SplittableRandom(3))));
        var rolls = new HashSet<List<ItemInstance>>();
        for (int seed = 0; seed < 20; seed++) rolls.add(items(Stock.roll(pool, EARLY, heroes, 2, new SplittableRandom(seed))));
        assertTrue(rolls.size() > 10);
    }

    @Test
    void aPoolTooSmallRepeatsRatherThanSellLess() {
        var stock = Stock.roll(List.of(PaladinWeapons.DULL_SWORD), EARLY, EnumSet.of(HeroClass.MAGE), 1, new SplittableRandom(1));
        assertEquals(3, stock.size());
    }

    @Test
    void everythingOnSaleCostsMoreThanItSellsFor() {
        for (var place : List.of(DEEP, new LootPlace(30, Rarity.LEGENDARY))) for (var item : Items.all()) {
            int price = Stock.roll(List.of(item), place, EnumSet.noneOf(HeroClass.class), 1, new SplittableRandom(1)).price(0);
            assertEquals(2.4 * item.value(), price, 0.5, item.id());
            assertTrue(price > item.value(), item.id());
        }
    }

    @Test
    void aBrokenSaveIsRefused() {
        var saved = new GameSave.SavedStock();
        saved.items = new SavedItem[]{SavedItem.of(ItemInstance.plain(PaladinWeapons.DULL_SWORD, 4), null)};
        assertThrows(IllegalArgumentException.class, () -> Stock.restore(saved));
        saved.sold = new boolean[1];
        assertEquals(1, Stock.restore(saved).size());
        assertEquals(4, Stock.restore(saved).item(0).level());
        saved.items[0].level = 0;
        assertThrows(IllegalArgumentException.class, () -> Stock.restore(saved));
        saved.items[0].level = 4;
        saved.items[0].id = "no such item";
        assertThrows(IllegalArgumentException.class, () -> Stock.restore(saved));
    }
}
