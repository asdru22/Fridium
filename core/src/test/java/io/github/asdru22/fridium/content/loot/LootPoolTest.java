package io.github.asdru22.fridium.content.loot;

import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.content.items.ArcherWeapons;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.content.items.Items;
import io.github.asdru22.fridium.content.items.PaladinWeapons;
import io.github.asdru22.fridium.content.route.Zones;
import io.github.asdru22.fridium.content.sets.ArmorSetDef;
import io.github.asdru22.fridium.items.ItemType;
import io.github.asdru22.fridium.items.Rarity;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.sprites.Sprites;
import io.github.asdru22.fridium.stats.Stat;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

class LootPoolTest {
    private static final int ROLLS = 40_000;
    private static final List<ItemDef.Bonus> BONUS = List.of(ItemDef.Bonus.flat(Stat.DEFENSE, 1));
    private static final LootPlace EARLY = new LootPlace(3, Rarity.EPIC), DEEP = new LootPlace(9, Rarity.LEGENDARY);

    private static Finder finder(HeroClass hero, LootPlace place) {
        return new Finder(Heroes.of(hero), 0, place);
    }

    private static ItemDef item(String id, ItemType type, Rarity rarity, ArmorSetDef set) {
        return ItemDef.builder(id).sprite(Sprites.MISSING_ITEM).type(type).rarity(rarity).set(set).build();
    }

    /**
     * Share of the rolls of {@code items} that suit {@code finder}'s hero.
     */
    private static double suited(Collection<ItemDef> items, Finder finder) {
        var rng = new SplittableRandom(1);
        int suited = 0;
        for (int i = 0; i < ROLLS; i++)
            if (LootPool.roll(items, RarityOdds.ORDINARY, finder, rng).orElseThrow().suits(finder.hero())) suited++;
        return suited / (double) ROLLS;
    }

    @Test
    void everyItemIsInExactlyOnePool() {
        for (var item : Items.all()) {
            int in = 0;
            for (var pool : LootPool.values()) if (pool.items().contains(item)) in++;
            assertEquals(1, in, item.id());
        }
    }

    @Test
    void sixOfTenWeaponsSuitTheFinderWhateverThereIsOfEither() {
        for (var hero : HeroClass.values()) for (var place : List.of(EARLY, DEEP))
            assertEquals(0.6, suited(LootPool.WEAPONS.items(), finder(hero, place)), 0.01, hero.name());
        // One suits, nine do not, and the other way round.
        var one = new ArrayList<>(List.of(item("sword", ItemType.SWORD, Rarity.EPIC, null)));
        for (int i = 0; i < 9; i++) one.add(item("bow" + i, ItemType.BOW, Rarity.COMMON, null));
        assertEquals(0.6, suited(one, finder(HeroClass.PALADIN, EARLY)), 0.01);
        assertEquals(0.6, suited(one, finder(HeroClass.ARCHER, EARLY)), 0.01);
    }

    @Test
    void sixOfTenPiecesOfArmorSuitTheFinderOnceSetsNameAClass() {
        var paladins = new ArmorSetDef("paladins", HeroClass.PALADIN, BONUS, level -> List.of());
        var archers = new ArmorSetDef("archers", HeroClass.ARCHER, BONUS, level -> List.of());
        var anyones = new ArmorSetDef("anyones", null, BONUS, level -> List.of());
        var armor = List.of(item("a", ItemType.HELMET, Rarity.RARE, archers), item("b", ItemType.BOOTS, Rarity.RARE, archers),
            item("c", ItemType.HELMET, Rarity.RARE, paladins), item("d", ItemType.BOOTS, Rarity.COMMON, archers));
        assertEquals(0.6, suited(armor, finder(HeroClass.PALADIN, EARLY)), 0.01);
        assertEquals(0.6, suited(armor, finder(HeroClass.ARCHER, EARLY)), 0.01);
        assertEquals(0, suited(armor, finder(HeroClass.MAGE, EARLY)), "nothing is a mage's");
        for (var hero : HeroClass.values()) {
            assertTrue(item("e", ItemType.HELMET, Rarity.RARE, anyones).suits(Heroes.of(hero)));
            assertTrue(item("f", ItemType.HELMET, Rarity.RARE, null).suits(Heroes.of(hero)));
        }
    }

    @Test
    void aSideWithNothingToFindLeavesEverythingToTheOther() {
        var paladin = finder(HeroClass.PALADIN, EARLY);
        assertEquals(1, suited(List.of(PaladinWeapons.DULL_SWORD), paladin));
        assertEquals(0, suited(List.of(ArcherWeapons.BOW), paladin));
        // What suits is there, but too rare for the place.
        var hidden = List.of(item("sword", ItemType.SWORD, Rarity.LEGENDARY, null), ArcherWeapons.BOW);
        assertEquals(0, suited(hidden, paladin));
        assertEquals(0.6, suited(hidden, finder(HeroClass.PALADIN, DEEP)), 0.01);
        assertEquals(Optional.empty(), LootPool.roll(List.of(), RarityOdds.ORDINARY, paladin, new SplittableRandom(1)));
        assertEquals(Optional.empty(), LootPool.roll(hidden.subList(0, 1), RarityOdds.ORDINARY, paladin, new SplittableRandom(1)));
    }

    @Test
    void artefactsAreTheSameForEveryone() {
        for (var hero : HeroClass.values()) {
            var here = new SplittableRandom(5);
            var there = new SplittableRandom(5);
            for (int i = 0; i < 200; i++)
                assertEquals(LootPool.ARTEFACTS.roll(RarityOdds.ORDINARY, finder(HeroClass.PALADIN, DEEP), there),
                    LootPool.ARTEFACTS.roll(RarityOdds.ORDINARY, finder(hero, DEEP), here));
        }
    }

    /**
     * How often each rarity came up out of one item of each, all suiting.
     */
    private static Map<Rarity, Double> rarities(RarityOdds odds, LootPlace place, double luck) {
        var items = new ArrayList<ItemDef>();
        for (var rarity : Rarity.values()) items.add(item("a_" + rarity, ItemType.ARTEFACT, rarity, null));
        // More of one rarity do not make it more common.
        for (int i = 0; i < 5; i++) items.add(item("b_" + i, ItemType.ARTEFACT, Rarity.EPIC, null));
        var counts = new EnumMap<Rarity, Double>(Rarity.class);
        for (var rarity : Rarity.values()) counts.put(rarity, 0.0);
        var rng = new SplittableRandom(3);
        for (int i = 0; i < ROLLS; i++)
            counts.merge(odds.pick(items, place, luck, rng).orElseThrow().rarity(), 1.0 / ROLLS, Double::sum);
        return counts;
    }

    @Test
    void rarerItemsAreFoundLessOftenAndLegendaryOnesOnlyWhereAllowed() {
        var deep = rarities(RarityOdds.ORDINARY, DEEP, 0);
        assertEquals(0.50, deep.get(Rarity.COMMON), 0.01);
        assertEquals(0.33, deep.get(Rarity.RARE), 0.01);
        assertEquals(0.14, deep.get(Rarity.EPIC), 0.01);
        assertEquals(0.03, deep.get(Rarity.LEGENDARY), 0.005);
        assertEquals(0, deep.get(Rarity.MYTHIC));
        var early = rarities(RarityOdds.ORDINARY, EARLY, 0);
        assertEquals(0, early.get(Rarity.LEGENDARY));
        assertEquals(50 / 97.0, early.get(Rarity.COMMON), 0.01);
        var prize = rarities(RarityOdds.PRIZE, EARLY.prize(), 0);
        assertEquals(0.13, prize.get(Rarity.LEGENDARY), 0.01);
        assertTrue(prize.get(Rarity.EPIC) > deep.get(Rarity.EPIC));
        assertTrue(rarities(RarityOdds.ORDINARY, DEEP, 5).get(Rarity.LEGENDARY) > 0.08, "luck pulls the rare up");
    }

    @Test
    void legendariesAreFoundFromTheFirstBossOn() {
        for (long seed = 0; seed < 5; seed++) for (int depth = 1; depth < 20; depth++) {
            var zone = Zones.of(seed, depth);
            var place = LootPlace.room(depth, zone);
            assertEquals(depth, place.level());
            assertEquals(zone.zone() > 1, place.allows(Rarity.LEGENDARY), "depth " + depth);
            assertTrue(place.allows(Rarity.EPIC));
            assertTrue(place.prize().allows(Rarity.LEGENDARY));
            assertEquals(depth, place.prize().level());
        }
        assertFalse(LootPlace.NO_ROOM.allows(Rarity.LEGENDARY));
        assertEquals(1, LootPlace.NO_ROOM.level());
        assertThrows(IllegalArgumentException.class, () -> new LootPlace(0, Rarity.EPIC));
    }

    @Test
    void aChestGivesOneItemTheFirstBosssTwoAndLaterBossesThree() {
        var rng = new SplittableRandom(1);
        for (var place : List.of(EARLY, DEEP)) for (int i = 0; i < 500; i++) {
            var finder = finder(HeroClass.MAGE, place);
            assertEquals(1, LootTables.CHEST.roll(rng, finder).size());
            assertEquals(2, LootTables.BOSS_CHEST.roll(rng, finder).size());
            assertEquals(3, LootTables.GREATER_BOSS_CHEST.roll(rng, finder).size());
        }
    }

    @Test
    void aMobDropsSomethingEightTimesInAHundredArmorTwiceAsOften() {
        var rng = new SplittableRandom(1);
        int weapons = 0, armor = 0;
        for (int i = 0; i < ROLLS; i++)
            for (var item : LootTables.MOB.roll(rng, finder(HeroClass.ROUGE, DEEP))) {
                assertNotEquals(ItemType.ARTEFACT, item.type());
                if (LootPool.WEAPONS.items().contains(item)) weapons++;
                else armor++;
            }
        assertEquals(0.08, (weapons + armor) / (double) ROLLS, 0.005);
        assertEquals(2, armor / (double) weapons, 0.25);
    }

    @Test
    void mapsThatNameATableOfOneTierStillLoad() {
        for (var n : List.of("_2", "_3")) {
            assertSame(LootTables.WEAPONS, LootTables.get("weapons" + n));
            assertSame(LootTables.ARMOR, LootTables.get("armor" + n));
            assertSame(LootTables.MOB, LootTables.get("orc" + n));
            assertSame(LootTables.CHEST, LootTables.get("chest" + n));
            assertSame(LootTables.BOSS_CHEST, LootTables.get("boss_chest" + n));
        }
        assertSame(LootTables.GREATER_BOSS_CHEST, LootTables.get("chest_prize"));
        assertFalse(LootTables.ids().contains("chest_2"), "the editor offers only what there is");
        for (var id : LootTables.ids()) assertEquals(id, LootTables.id(LootTables.get(id)));
        assertThrows(IllegalArgumentException.class, () -> LootTables.get("chest_4"));
        assertThrows(IllegalArgumentException.class, () -> LootTables.get(null));
    }
}
