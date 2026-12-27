package io.github.asdru22.fridium.content.progression;

import io.github.asdru22.fridium.content.items.ItemDef.Bonus;
import io.github.asdru22.fridium.stats.Stat;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ItemGrowthTest {
    @Test
    void aLevelOneItemIsAsDefinedAndEachLevelMultipliesTheOneBefore() {
        assertEquals(1, ItemGrowth.damage(1));
        assertEquals(1, ItemGrowth.health(1));
        assertEquals(1.08, ItemGrowth.damage(2), 1e-12);
        assertEquals(1.1, ItemGrowth.health(2), 1e-12);
        assertEquals(1.4693280768, ItemGrowth.damage(6), 1e-9);
        assertEquals(1.61051, ItemGrowth.health(6), 1e-9);
    }

    @Test
    void noLevelIsBelowOne() {
        assertThrows(IllegalArgumentException.class, () -> ItemGrowth.damage(0));
        assertThrows(IllegalArgumentException.class, () -> ItemGrowth.health(-1));
    }

    @Test
    void onlyFlatDamageAndHealthGrow() {
        assertEquals(Bonus.flat(Stat.DAMAGE, 10.8), ItemGrowth.grown(Bonus.flat(Stat.DAMAGE, 10), 2));
        assertEquals(11, ItemGrowth.grown(Bonus.flat(Stat.MAX_HEALTH, 10), 2).value(), 1e-12);
        for (var stat : Stat.values()) {
            for (var bonus : new Bonus[]{Bonus.percent(stat, 10), Bonus.multiplier(stat, 1.5)})
                assertEquals(bonus, ItemGrowth.grown(bonus, 20));
            if (stat != Stat.DAMAGE && stat != Stat.MAX_HEALTH)
                assertEquals(Bonus.flat(stat, 3), ItemGrowth.grown(Bonus.flat(stat, 3), 20), stat.name());
        }
    }
}
