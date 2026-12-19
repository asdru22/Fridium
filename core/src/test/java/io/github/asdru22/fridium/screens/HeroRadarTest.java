package io.github.asdru22.fridium.screens;

import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.stats.Stat;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

class HeroRadarTest {
    private final HeroRadar radar = HeroRadar.of(Arrays.stream(HeroClass.values()).map(Heroes::of).toList());

    @Test
    void theHighestOfEachStatReachesTheEndAndOthersCompareToIt() {
        int health = radar.axes().indexOf(Stat.MAX_HEALTH);
        assertEquals(1, radar.shares().get(HeroClass.PALADIN)[health], 1e-9);
        assertEquals(60.0 / 90, radar.shares().get(HeroClass.MAGE)[health], 1e-9);
    }

    @Test
    void statsNoHeroHasAndOtherStatsHaveNoAxis() {
        assertFalse(radar.axes().contains(Stat.DAMAGE));
        assertFalse(radar.axes().contains(Stat.JUMP_STRENGTH));
    }
}
