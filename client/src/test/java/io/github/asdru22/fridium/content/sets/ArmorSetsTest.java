package io.github.asdru22.fridium.content.sets;

import com.badlogic.gdx.files.FileHandle;
import io.github.asdru22.fridium.combat.perks.HealOnCast;
import io.github.asdru22.fridium.combat.perks.ManaShield;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.content.items.Items;
import io.github.asdru22.fridium.content.loot.Finder;
import io.github.asdru22.fridium.content.loot.LootPlace;
import io.github.asdru22.fridium.content.loot.LootPool;
import io.github.asdru22.fridium.content.loot.RarityOdds;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.items.Rarity;
import io.github.asdru22.fridium.physics.ReachShape.Sphere;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.sprites.Sprites;
import io.github.asdru22.fridium.stats.Loadout;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.text.Language;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.ui.Descriptions;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/**
 * What the armor sets are: the table of {@code docs/plan.md}, their numbers and how they are found.
 */
class ArmorSetsTest {
    private record Kind(HeroClass hero, Rarity rarity) {
    }

    private static final Map<String, Kind> TABLE = Map.of(
        "ironclad", new Kind(HeroClass.PALADIN, Rarity.RARE), "templar", new Kind(HeroClass.PALADIN, Rarity.EPIC),
        "hunter", new Kind(HeroClass.ARCHER, Rarity.RARE), "gale", new Kind(HeroClass.ARCHER, Rarity.EPIC),
        "spellblade", new Kind(HeroClass.MAGE, Rarity.RARE), "void", new Kind(HeroClass.MAGE, Rarity.EPIC),
        "shadow", new Kind(HeroClass.ROUGE, Rarity.RARE), "cutthroat", new Kind(HeroClass.ROUGE, Rarity.EPIC));

    private static List<ItemDef> pieces(ArmorSetDef set) {
        return List.of(Items.get(set.id() + "_helmet"), Items.get(set.id() + "_chestplate"), Items.get(set.id() + "_boots"));
    }

    private static Loadout worn(ArmorSetDef set, int... levels) {
        var pieces = pieces(set);
        return Loadout.of(java.util.stream.IntStream.range(0, levels.length)
            .mapToObj(i -> ItemInstance.plain(pieces.get(i), levels[i])).toList());
    }

    /**
     * The value of {@code stat} for a hero that has {@code base} of it.
     */
    private static double value(Loadout loadout, Stat stat, double base) {
        return loadout.stats().evaluate(stat, base);
    }

    @Test
    void theyAreTheEightOfThePlanWithTheirTwentyFourPieces() {
        assertEquals(TABLE.keySet(), ArmorSets.all().stream().map(ArmorSetDef::id).collect(Collectors.toSet()));
        for (var set : ArmorSets.all()) {
            var kind = TABLE.get(set.id());
            assertEquals(kind.hero, set.hero(), set.id());
            for (var hero : HeroClass.values()) assertEquals(hero == kind.hero, set.suits(hero), set.id());
            for (var piece : pieces(set)) {
                assertSame(set, piece.set(), piece.id());
                assertEquals(kind.rarity, piece.rarity(), piece.id());
                assertNotEquals(Sprites.MISSING_ITEM, piece.sprite(), piece.id());
            }
        }
        assertEquals(24, LootPool.ARMOR.items().size());
        assertTrue(LootPool.ARMOR.items().stream().allMatch(item -> item.set() != null));
    }

    @Test
    void everyPieceGivesHealthThatGrowsAndAShareOfTheRestThatDoesNot() {
        for (var item : LootPool.ARMOR.items()) {
            var first = item.stats(1);
            var tenth = item.stats(10);
            assertTrue(item.bonuses().size() >= 2, item.id());
            assertTrue(first.evaluate(Stat.MAX_HEALTH, 0) > 0, item.id());
            for (var bonus : item.bonuses()) {
                double growth = bonus.stat() == Stat.MAX_HEALTH ? Math.pow(1.1, 9) : 1;
                double base = 100;
                assertEquals((first.evaluate(bonus.stat(), base) - base) * growth, tenth.evaluate(bonus.stat(), base) - base,
                    1e-6, item.id() + " " + bonus.stat());
            }
        }
    }

    /**
     * The totals of each set at level 1: 36 health for all but the Void, which has half.
     */
    @Test
    void theirNumbersAtLevelOne() {
        for (var set : ArmorSets.all())
            assertEquals(set == ArmorSets.VOID ? 18 : 36, value(worn(set, 1, 1, 1), Stat.MAX_HEALTH, 0), 1e-9, set.id());
        assertEquals(15, value(worn(ArmorSets.IRONCLAD, 1, 1, 1), Stat.DEFENSE, 0), 1e-9);
        assertEquals(2, value(worn(ArmorSets.TEMPLAR, 1, 1, 1), Stat.MANA_REGEN, 0), 1e-9);
        assertEquals(15, value(worn(ArmorSets.TEMPLAR, 1, 1, 1), Stat.COOLDOWN_REDUCTION, 0), 1e-9);
        assertEquals(0.08, value(worn(ArmorSets.HUNTER, 1, 1, 1), Stat.CRIT_CHANCE, 0), 1e-9);
        assertEquals(11.5, value(worn(ArmorSets.HUNTER, 1, 1, 1), Stat.RANGE, 10), 1e-9);
        assertEquals(1.04, value(worn(ArmorSets.GALE, 1, 1, 1), Stat.ATTACK_SPEED, 1), 1e-9);
        assertEquals(4.12, value(worn(ArmorSets.GALE, 1, 1, 1), Stat.MOVE_SPEED, 4), 1e-9);
        assertEquals(12, value(worn(ArmorSets.SPELLBLADE, 1, 1, 1), Stat.ABILITY_DAMAGE, 10), 1e-9);
        assertEquals(2, value(worn(ArmorSets.SPELLBLADE, 1, 1, 1), Stat.MANA_REGEN, 0), 1e-9);
        assertEquals(60, value(worn(ArmorSets.VOID, 1, 1, 1), Stat.MAX_MANA, 0), 1e-9);
        assertEquals(0.12, value(worn(ArmorSets.SHADOW, 1, 1, 1), Stat.DODGE_CHANCE, 0), 1e-9);
        assertEquals(4.24, value(worn(ArmorSets.SHADOW, 1, 1, 1), Stat.MOVE_SPEED, 4), 1e-9);
        assertEquals(0.12, value(worn(ArmorSets.CUTTHROAT, 1, 1, 1), Stat.CRIT_CHANCE, 0), 1e-9);
        assertEquals(0.4, value(worn(ArmorSets.CUTTHROAT, 1, 1, 1), Stat.CRIT_MULTIPLIER, 0), 1e-9);
    }

    @Test
    void twoPiecesGiveNoBonusAndThreeDo() {
        for (var set : ArmorSets.all()) {
            assertTrue(worn(set, 1, 1).perks().isEmpty(), set.id());
            assertEquals(1, worn(set, 1, 1, 1).perks().size(), set.id());
        }
        var mixed = Loadout.of(List.of(ItemInstance.plain(Items.get("ironclad_helmet")),
            ItemInstance.plain(Items.get("ironclad_chestplate")), ItemInstance.plain(Items.get("templar_boots"))));
        assertTrue(mixed.perks().isEmpty());
    }

    @Test
    void aBonusHasTheLevelOfTheLowestPiece() {
        assertEquals(List.of(new HealOnCast(6, new Sphere(3))), worn(ArmorSets.TEMPLAR, 1, 9, 9).perks());
        assertEquals(List.of(new HealOnCast(6 * Math.pow(1.1, 3), new Sphere(3))), worn(ArmorSets.TEMPLAR, 6, 4, 9).perks());
        assertEquals(List.of(new ManaShield(30, Math.pow(1.1, 3))), worn(ArmorSets.VOID, 6, 5, 4).perks());
    }

    @Test
    void descriptionsNameTheNumbersOfTheirLevelInBothLanguages() {
        var stats = new StatsComponent().with(Stat.MAX_HEALTH, 100);
        for (var language : Language.values()) {
            Text.load(new FileHandle(new File("../assets/i18n/strings")), language);
            var heal = Descriptions.of(ArmorSets.TEMPLAR.description(1), stats);
            assertTrue(heal.contains("6") && heal.contains("3"), heal);
            assertNotEquals(heal, Descriptions.of(ArmorSets.TEMPLAR.description(4), stats));
            assertNotEquals(Descriptions.of(ArmorSets.VOID.description(1), stats),
                Descriptions.of(ArmorSets.VOID.description(4), stats));
            var stored = Descriptions.of(ArmorSets.IRONCLAD.description(1), stats);
            assertTrue(stored.contains("30%") && stored.contains("25") && stored.contains("8s"), stored);
        }
    }

    @Test
    void sixOfTenPiecesFoundSuitTheirFinderAndEverySetTurnsUp() {
        int n = 20_000;
        for (var hero : HeroClass.values()) {
            var rng = new SplittableRandom(4);
            var finder = new Finder(Heroes.of(hero), 0, LootPlace.NO_ROOM);
            var found = new HashSet<ItemDef>();
            int suited = 0;
            for (int i = 0; i < n; i++) {
                var item = LootPool.ARMOR.roll(RarityOdds.ORDINARY, finder, rng).orElseThrow();
                found.add(item);
                if (item.set().hero() == hero) suited++;
            }
            assertEquals(0.6, suited / (double) n, 0.015, hero.name());
            assertEquals(24, found.size(), hero.name());
        }
    }
}
