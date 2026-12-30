package io.github.asdru22.fridium.content.progression;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MobGrowthTest {
    @Test
    void theFirstDepthChangesNothing() {
        assertEquals(MobGrowth.NONE, MobGrowth.atDepth(1));
    }

    @Test
    void depthsTenAndTwentyAreAsPlanned() {
        var ten = MobGrowth.atDepth(10);
        assertEquals(2.4, ten.health(), 0.05);
        assertEquals(2.2, ten.damage(), 0.05);
        assertEquals(3.5, ten.xp(), 0.05);
        var twenty = MobGrowth.atDepth(20);
        assertEquals(6.1, twenty.health(), 0.05);
        assertEquals(5.1, twenty.damage(), 0.05);
        assertEquals(14, twenty.xp(), 0.5);
    }

    @Test
    void theLevelIsTheDepthHoweverBigTheParty() {
        assertEquals(1, MobGrowth.atDepth(1).level());
        assertEquals(10, MobGrowth.atDepth(10).level());
        assertEquals(10, MobGrowth.atDepth(10).tougher(1.5).level());
    }

    @Test
    void thereIsNoDepthBelowTheFirst() {
        assertThrows(IllegalArgumentException.class, () -> MobGrowth.atDepth(0));
    }
}
