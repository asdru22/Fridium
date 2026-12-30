package io.github.asdru22.fridium.level;

import com.badlogic.gdx.math.GridPoint2;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.level.Level;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PillarsTest {
    /**
     * Floor 4 by 1, a pillar on it at 1, a brittle block as the floor itself at 2, a plain hill at 3.
     */
    private static Level level() {
        return Level.builder(4, 1)
            .column(0, 0, Blocks.stack(Blocks.GRASS))
            .column(1, 0, Blocks.stack(Blocks.GRASS, Blocks.PILLAR, Blocks.PILLAR, Blocks.BARRIER))
            .column(2, 0, Blocks.stack(Blocks.PILLAR))
            .column(3, 0, Blocks.stack(Blocks.GRASS, Blocks.DIRT)).build();
    }

    @Test
    void onlyWhatStandsOnAFloorAndIsBrittleIsAPillar() {
        assertEquals(List.of(new GridPoint2(1, 0)), Pillars.standing(level()));
        assertFalse(Pillars.stands(level(), -1, 0));
        assertFalse(Pillars.stands(level(), 1, 7));
        assertThrows(IllegalArgumentException.class, () -> Pillars.fall(level(), 3, 0));
    }

    @Test
    void oneThatFellLeavesTheFloorItStoodOn() {
        var level = level();
        var fall = Pillars.fall(level, 1, 0);
        assertEquals(Blocks.stack(Blocks.GRASS), fall.blocks());
        level.change(fall);
        assertTrue(Pillars.standing(level).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> Pillars.fall(level, 1, 0));
    }
}
