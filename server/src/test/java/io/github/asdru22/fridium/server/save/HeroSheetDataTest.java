package io.github.asdru22.fridium.server.save;

import io.github.asdru22.fridium.content.progression.LevelCurve;
import io.github.asdru22.fridium.content.enchantments.Enchantments;
import io.github.asdru22.fridium.content.skills.ArcherSkills;
import io.github.asdru22.fridium.content.skills.PaladinSkills;
import io.github.asdru22.fridium.items.Enchant;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.progression.LevelRewards;
import io.github.asdru22.fridium.stats.Stat;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class HeroSheetDataTest {
    private static HeroSheetData paladin() {
        var data = new HeroSheetData();
        data.hero = HeroClass.PALADIN;
        return data;
    }

    @Test
    void outOfRangeValuesAreBroughtIntoTheRules() {
        var data = paladin();
        data.level = LevelCurve.MAX_LEVEL + 5;
        data.xp = 999_999;
        data.coins = -3;
        data.skillPoints = 1000;
        var start = data.toStart();
        assertEquals(LevelCurve.MAX_LEVEL, start.level());
        assertEquals(0, start.xp(), "no XP at the cap");
        assertEquals(0, start.coins());
        assertEquals(LevelRewards.skillPoints(LevelCurve.MAX_LEVEL), start.skillPoints(),
            "no more points than the levels gave");
    }

    @Test
    void xpIsKeptShortOfTheNextLevel() {
        var data = paladin();
        data.level = 2;
        data.xp = 999_999;
        assertEquals(LevelCurve.xpToNext(2) - 1, data.toStart().xp());
    }

    /**
     * A save from before the archer had a tree of its own: its first skill is gone, some abilities now hang below skills
     * it never had, and Arrow Rain costs less than it did.
     */
    @Test
    void anOldArcherLoadsWithAllItsPoints() {
        var data = new HeroSheetData();
        data.hero = HeroClass.ARCHER;
        data.level = 12;
        data.skillPoints = 1;
        data.skills = new String[]{"damage-1", "arrow-rain", "arrow-rain-arrows", "light-beam", "light-beam-bounce",
            "healing-totem", "totem-mastery"};
        var skills = data.toStart().newSkills();
        assertArrayEquals(new String[]{ArcherSkills.ARROW_RAIN.id()}, skills.unlockedIds());
        assertEquals(LevelRewards.skillPoints(12), skills.points() + ArcherSkills.ARROW_RAIN.cost());
    }

    @Test
    void aSkillItsTreeDoesNotHaveIsDroppedAndTheOthersKept() {
        var data = paladin();
        data.level = 5;
        data.skills = new String[]{PaladinSkills.DASH.id(), "no_such_skill", PaladinSkills.TOUGHNESS.id()};
        var skills = data.toStart().newSkills();
        assertArrayEquals(new String[]{PaladinSkills.DASH.id(), PaladinSkills.TOUGHNESS.id()}, skills.unlockedIds());
        assertEquals(LevelRewards.skillPoints(5) - PaladinSkills.DASH.cost() - PaladinSkills.TOUGHNESS.cost(),
            skills.points());
    }

    /**
     * Only a dropped skill gives points back: a hero may have had fewer than its level gives.
     */
    @Test
    void pointsStayAsTheyWereWhenEverySkillIsKept() {
        var data = paladin();
        data.level = 5;
        data.skillPoints = 2;
        data.skills = new String[]{PaladinSkills.DASH.id()};
        assertEquals(2, data.toStart().skillPoints());
    }

    @Test
    void droppedSkillsNeverGiveMorePointsThanTheLevelDid() {
        var data = paladin();
        data.level = 1;
        data.skillPoints = 50;
        data.skills = new String[]{"no_such_skill", "nor_this_one"};
        assertEquals(LevelRewards.skillPoints(1), data.toStart().skillPoints());
    }

    @Test
    void anUnknownItemIsRefused() {
        var data = paladin();
        var item = new SavedItem();
        item.id = "no_such_item";
        item.level = 1;
        item.enchants = new String[0];
        item.levels = new int[0];
        data.bag = new SavedItem[]{item};
        assertThrows(IllegalArgumentException.class, data::toStart);
    }

    private static SavedItem item(String id, String enchant, int level, String offer) {
        var item = new SavedItem();
        item.id = id;
        item.level = 6;
        item.enchants = new String[]{enchant};
        item.levels = new int[]{level};
        item.offers = new String[]{offer};
        item.offerLevels = new int[]{1};
        item.offerSeed = 5;
        return item;
    }

    @Test
    void enchantmentsAnItemCannotHoldAnyMoreAreDroppedAndItsOffersMadeAnew() {
        var artefact = item("champions_amulet", "growth", 2, "siphon").toItem();
        assertTrue(artefact.enchants().isEmpty());
        assertTrue(artefact.offers().list().isEmpty());

        var helmet = item("ironclad_helmet", "siphon", 2, "protection");
        assertEquals(2, helmet.toItem().level(Enchantments.SIPHON));
        assertEquals(3, helmet.toItem().offers().list().size());
        assertEquals(helmet.toItem(), helmet.toItem(), "the same on every load");
    }

    @Test
    void enchantmentsAndOffersAnItemCanHoldStayAsTheyWere() {
        var item = item("ironclad_helmet", "siphon", 2, "siphon").toItem();
        assertEquals(List.of(new Enchant(Enchantments.SIPHON, 2)), item.enchants());
        assertEquals(List.of(new Enchant(Enchantments.SIPHON, 1)), item.offers().list());
        assertEquals(5, item.offers().next());
    }

    @Test
    void theLevelOfAnItemIsKeptAndOneBelowOneRefused() {
        var data = paladin();
        var item = item("ironclad_helmet", "siphon", 2, "siphon");
        assertEquals(6, item.toItem().level());
        assertEquals(6, SavedItem.of(item.toItem(), null).level);
        assertEquals(item.toItem(), SavedItem.of(item.toItem(), null).toItem());
        data.bag = new SavedItem[]{item};
        for (int level : new int[]{0, -3}) {
            item.level = level;
            assertThrows(IllegalArgumentException.class, data::toStart);
        }
    }

    @Test
    void aBaseStatThatIsGoneIsDroppedAndTheOthersKept() {
        var data = paladin();
        data.baseStats = new String[]{"no_such_stat", "damage"};
        data.baseStatValues = new double[]{3, 12};
        assertEquals(Map.of(Stat.DAMAGE, 12.0), data.toStart().newBaseStats().changes());
    }

    @Test
    void aSaveWithNoHeroClassIsRefused() {
        assertThrows(IllegalArgumentException.class, new HeroSheetData()::toStart);
    }
}
