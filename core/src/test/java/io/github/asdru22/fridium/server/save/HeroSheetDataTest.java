package io.github.asdru22.fridium.server.save;

import io.github.asdru22.fridium.content.progression.LevelCurve;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.progression.LevelRewards;
import org.junit.jupiter.api.Test;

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

    @Test
    void anUnknownSkillIsRefused() {
        var data = paladin();
        data.skills = new String[]{"no_such_skill"};
        assertThrows(IllegalArgumentException.class, data::toStart);
    }

    @Test
    void anUnknownItemIsRefused() {
        var data = paladin();
        var item = new Protocol.ItemData();
        item.id = "no_such_item";
        item.enchants = new String[0];
        item.levels = new int[0];
        data.bag = new Protocol.ItemData[]{item};
        assertThrows(IllegalArgumentException.class, data::toStart);
    }

    @Test
    void aSaveWithNoHeroClassIsRefused() {
        assertThrows(IllegalArgumentException.class, new HeroSheetData()::toStart);
    }
}
