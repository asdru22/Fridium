package io.github.asdru22.fridium.level;

import io.github.asdru22.fridium.content.blocks.BlockDef;
import io.github.asdru22.fridium.content.blocks.BlockState;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.LevelFormat;
import io.github.asdru22.fridium.content.level.Marker;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.content.level.TileChange;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LevelChangeTest {
    private static final List<BlockState> FLOOR = Blocks.stack(Blocks.CASTLE_FLOOR);
    private static final List<BlockState> PILLAR = Blocks.stack(Blocks.CASTLE_FLOOR, Blocks.WALL, Blocks.WALL, Blocks.BARRIER);

    /**
     * Floor 5 by 3 with a hero spawn at (0, 0) and {@code middle} at (2, 1).
     */
    private static Level around(List<BlockState> middle) {
        var b = Level.builder(5, 3);
        for (int f = 0; f < 5; f++) for (int g = 0; g < 3; g++) b.column(f, g, FLOOR);
        return b.column(2, 1, middle).mark(new Marker(MarkerKind.HERO, 0, 0)).build();
    }

    private static TileChange middle(BlockDef... blocks) {
        return new TileChange(2, 1, Blocks.stack(blocks));
    }

    @Test
    void aFallenPillarIsFloorToEveryQuestion() {
        var level = around(PILLAR);
        assertTrue(level.closed(2, 1) && level.barredAt(2, 1, 9));
        assertEquals(2, level.maxBlocks());

        level.change(middle(Blocks.CASTLE_FLOOR, Blocks.BUSH));

        assertFalse(level.closed(2, 1) || level.barredAt(2, 1, 9));
        assertEquals(Level.FLOOR_H, level.top(2, 1));
        assertEquals(Level.FLOOR_H, level.floor(2, 1, 5));
        assertEquals(Float.POSITIVE_INFINITY, level.ceiling(2, 1, 2, 1, 0, 1));
        assertTrue(Float.isNaN(level.blockTop(2, 1, 2)));
        assertEquals(0, level.maxBlocks(), "no tile is raised any more");
        assertEquals(Blocks.stack(Blocks.CASTLE_FLOOR, Blocks.BUSH), level.column(2, 1));
        assertSame(Blocks.CASTLE_FLOOR.state(), level.highestDrawn(2, 1), "a bush is no ground");
    }

    /**
     * Whatever a level works out of its tiles is worked out again.
     */
    @Test
    void aChangedLevelIsTheLevelBuiltSo() {
        var changed = around(PILLAR);
        changed.change(middle(Blocks.DIRT, Blocks.AIR, Blocks.DIRT));
        var built = around(Blocks.stack(Blocks.DIRT, Blocks.AIR, Blocks.DIRT));
        assertEquals(LevelFormat.write(built), LevelFormat.write(changed));
        for (float h = 0; h < 4; h += 0.25f) {
            assertEquals(built.floor(2, 1, h), changed.floor(2, 1, h));
            assertEquals(built.ceiling(2, 1, 2, 1, 0, h), changed.ceiling(2, 1, 2, 1, 0, h));
            assertEquals(built.blockTop(2, 1, h), changed.blockTop(2, 1, h));
        }
        assertEquals(built.maxBlocks(), changed.maxBlocks());
        assertEquals(built.closed(2, 1), changed.closed(2, 1));
    }

    @Test
    void aCopyAndItsOriginalChangeApart() {
        var map = around(PILLAR);
        var before = LevelFormat.writeCompact(map);
        var played = map.copy();
        assertEquals(before, LevelFormat.writeCompact(played));
        played.change(middle(Blocks.CASTLE_FLOOR));
        assertEquals(before, LevelFormat.writeCompact(map));
        assertEquals(2, map.maxBlocks());
        assertFalse(played.closed(2, 1));
    }

    @Test
    void aLevelWithNoSpawnAndNoDoorStillHasATileToStandOn() {
        var level = Level.builder(2, 1).column(0, 0, FLOOR).column(1, 0, PILLAR).build();
        assertEquals(0, level.spawns().first().x);
        var before = LevelFormat.writeCompact(level);
        assertThrows(IllegalArgumentException.class, () -> level.change(new TileChange(0, 0, PILLAR)));
        assertEquals(before, LevelFormat.writeCompact(level), "refused whole");
        level.change(new TileChange(1, 0, FLOOR));
        level.change(new TileChange(0, 0, PILLAR));
        assertEquals(1, level.spawns().first().x);
    }

    @Test
    void whatNoMapMayHoldIsRefusedAndChangesNothing() {
        var level = around(PILLAR);
        var before = LevelFormat.writeCompact(level);
        for (var bad : List.of(new TileChange(5, 0, FLOOR), middle(Blocks.HALF_GRASS, Blocks.DIRT),
            middle(Blocks.DIRT, Blocks.AIR), middle(Blocks.BUSH)))
            assertThrows(IllegalArgumentException.class, () -> level.change(bad));
        assertEquals(before, LevelFormat.writeCompact(level));
    }

    @Test
    void aChangeComesBackFromItsIdsAndItsMessage() {
        for (var change : List.of(middle(), middle(Blocks.DIRT, Blocks.AIR, Blocks.HALF_GRASS),
            middle(Blocks.CASTLE_FLOOR, Blocks.BUSH))) {
            assertEquals(change, TileChange.of(2, 1, change.blockIds()));
            assertEquals(change, TileChange.of(change.toMessage(7)));
            assertEquals(7, change.toMessage(7).tick);
        }
        assertThrows(IllegalArgumentException.class, () -> TileChange.of(0, 0, "no_such_block"));
    }
}
