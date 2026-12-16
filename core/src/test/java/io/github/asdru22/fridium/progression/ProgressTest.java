package io.github.asdru22.fridium.progression;

import io.github.asdru22.fridium.content.progression.LevelCurve;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ProgressTest {
    @Test
    void startsAtLevelZeroWithNothing() {
        var p = new Progress();
        assertEquals(0, p.level());
        assertEquals(0, p.xp());
        assertEquals(0, p.coins());
        assertEquals(LevelCurve.xpToNext(0), p.xpToNext());
    }

    @Test
    void curveFollowsTheFormula() {
        assertEquals(20, LevelCurve.xpToNext(0));
        assertEquals(57, LevelCurve.xpToNext(1));
        assertEquals(104, LevelCurve.xpToNext(2));
    }

    @Test
    void xpBelowTheNextLevelOnlyAddsUp() {
        var p = new Progress();
        assertEquals(0, p.gainXp(19));
        assertEquals(0, p.level());
        assertEquals(19, p.xp());
    }

    @Test
    void leftoverXpCarriesOverThroughSeveralLevelUps() {
        var p = new Progress();
        int need = LevelCurve.xpToNext(0) + LevelCurve.xpToNext(1) + LevelCurve.xpToNext(2);
        assertEquals(3, p.gainXp(need + 5));
        assertEquals(3, p.level());
        assertEquals(5, p.xp());
        assertEquals(LevelCurve.xpToNext(3), p.xpToNext());
    }

    @Test
    void stopsAtTheCapAndLosesFurtherXp() {
        var p = new Progress();
        assertEquals(LevelCurve.MAX_LEVEL, p.gainXp(Integer.MAX_VALUE / 2));
        assertEquals(LevelCurve.MAX_LEVEL, p.level());
        assertEquals(0, p.xp());
        assertEquals(0, p.xpToNext());
        assertEquals(0, p.gainXp(1000));
        assertEquals(0, p.xp());
    }

    @Test
    void spendsOnlyWhatItHas() {
        var p = new Progress();
        p.addCoins(10);
        assertFalse(p.spend(11));
        assertEquals(10, p.coins());
        assertTrue(p.spend(10));
        assertEquals(0, p.coins());
    }

    @Test
    void refusesNegativeAmounts() {
        var p = new Progress();
        assertThrows(IllegalArgumentException.class, () -> p.gainXp(-1));
        assertThrows(IllegalArgumentException.class, () -> p.addCoins(-1));
        assertThrows(IllegalArgumentException.class, () -> p.spend(-1));
    }
}
