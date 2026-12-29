package io.github.asdru22.fridium.level;

import io.github.asdru22.fridium.content.blocks.BlockDef;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.decos.Decos;
import io.github.asdru22.fridium.content.level.Column;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.LevelFormat;
import io.github.asdru22.fridium.content.level.Marker;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.content.level.TileChange;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LevelChangeTest {
    private static final List<BlockDef> FLOOR = List.of(Blocks.CASTLE_FLOOR);
    private static final List<BlockDef> PILLAR = List.of(Blocks.CASTLE_FLOOR, Blocks.CASTLE_WALL, Blocks.CASTLE_WALL,
        Blocks.CASTLE_WALL);

    /**
     * Floor 5 by 3 with a hero spawn at (0, 0) and {@code middle} at (2, 1).
     */
    private static Level around(List<BlockDef> middle) {
        var b = Level.builder(5, 3);
        for (int f = 0; f < 5; f++) for (int g = 0; g < 3; g++) b.column(f, g, FLOOR);
        return b.column(2, 1, middle).mark(new Marker(MarkerKind.HERO, 0, 0)).build();
    }

    private static TileChange middle(BlockDef... blocks) {
        return new TileChange(2, 1, List.of(blocks), null);
    }

    @Test
    void aFallenPillarIsFloorToEveryQuestion() {
        var level = around(PILLAR);
        assertTrue(level.solid(2, 1) && level.sealedAt(2, 1));
        assertEquals(3, level.maxBlocks());

        level.change(new TileChange(2, 1, FLOOR, Decos.all().iterator().next()));

        assertFalse(level.solid(2, 1) || level.solidAt(2, 1) || level.sealedAt(2, 1));
        assertEquals(Level.FLOOR_H, level.top(2, 1));
        assertEquals(Level.FLOOR_H, level.floor(2, 1, 5));
        assertEquals(Level.FLOOR_H, level.walkTop(2, 1, 1));
        assertEquals(Float.POSITIVE_INFINITY, level.ceiling(2, 1, 1));
        assertTrue(Float.isNaN(level.blockTop(2, 1, 2)));
        assertEquals(0, level.maxBlocks(), "no tile is raised any more");
        assertEquals(FLOOR, level.column(2, 1));
        assertSame(Blocks.CASTLE_FLOOR, level.highestDrawn(2, 1));
        assertSame(Decos.all().iterator().next(), level.deco(2, 1));
    }

    /**
     * Whatever a level works out of its tiles is worked out again.
     */
    @Test
    void aChangedLevelIsTheLevelBuiltSo() {
        var changed = around(PILLAR);
        changed.change(middle(Blocks.DIRT, Blocks.AIR, Blocks.DIRT));
        var built = around(List.of(Blocks.DIRT, Blocks.AIR, Blocks.DIRT));
        assertEquals(LevelFormat.write(built), LevelFormat.write(changed));
        for (float h = 0; h < 4; h += 0.25f) {
            assertEquals(built.floor(2, 1, h), changed.floor(2, 1, h));
            assertEquals(built.ceiling(2, 1, h), changed.ceiling(2, 1, h));
            assertEquals(built.blockTop(2, 1, h), changed.blockTop(2, 1, h));
        }
        assertEquals(built.maxBlocks(), changed.maxBlocks());
        assertEquals(built.walkTop(2, 1, 1), changed.walkTop(2, 1, 1));
    }

    @Test
    void aCopyAndItsOriginalChangeApart() {
        var map = around(PILLAR);
        var before = LevelFormat.writeCompact(map);
        var played = map.copy();
        assertEquals(before, LevelFormat.writeCompact(played));
        played.change(middle(Blocks.CASTLE_FLOOR));
        assertEquals(before, LevelFormat.writeCompact(map));
        assertEquals(3, map.maxBlocks());
        assertFalse(played.solid(2, 1));
    }

    @Test
    void aLevelWithNoSpawnAndNoDoorStillHasATileToStandOn() {
        var level = Level.builder(2, 1).column(0, 0, FLOOR).column(1, 0, PILLAR).build();
        assertEquals(0, level.spawns().first().x);
        var before = LevelFormat.writeCompact(level);
        assertThrows(IllegalArgumentException.class, () -> level.change(new TileChange(0, 0, PILLAR, null)));
        assertEquals(before, LevelFormat.writeCompact(level), "refused whole");
        level.change(new TileChange(1, 0, FLOOR, null));
        level.change(new TileChange(0, 0, PILLAR, null));
        assertEquals(1, level.spawns().first().x);
    }

    @Test
    void whatNoMapMayHoldIsRefusedAndChangesNothing() {
        var level = around(PILLAR);
        var before = LevelFormat.writeCompact(level);
        var deco = Decos.all().iterator().next();
        for (var bad : List.of(new TileChange(5, 0, FLOOR, null), middle(Blocks.HALF_GRASS, Blocks.DIRT),
            middle(Blocks.DIRT, Blocks.AIR), new TileChange(2, 1, List.of(), deco)))
            assertThrows(IllegalArgumentException.class, () -> level.change(bad));
        assertEquals(before, LevelFormat.writeCompact(level));
    }

    @Test
    void aChangeComesBackFromItsIdsAndItsMessage() {
        for (var change : List.of(middle(), middle(Blocks.DIRT, Blocks.AIR, Blocks.HALF_GRASS),
            new TileChange(2, 1, FLOOR, Decos.all().iterator().next()))) {
            assertEquals(change, TileChange.of(2, 1, change.blockIds(), change.decoId()));
            assertEquals(change, TileChange.of(change.toMessage(7)));
            assertEquals(7, change.toMessage(7).tick);
        }
        assertThrows(IllegalArgumentException.class, () -> TileChange.of(0, 0, "no_such_block", null));
    }

    private static boolean opens(List<BlockDef> before, BlockDef... after) {
        return new Column(List.of(after)).opens(new Column(before));
    }

    @Test
    void onlyWhatLeavesRoomForEveryoneOpens() {
        var hill = List.of(Blocks.DIRT, Blocks.DIRT);
        assertTrue(opens(PILLAR, Blocks.CASTLE_FLOOR));
        assertTrue(opens(PILLAR, Blocks.DIRT, Blocks.HALF_GRASS), "rubble: nobody was in the pillar");
        assertTrue(opens(hill, Blocks.DIRT));
        assertTrue(opens(hill, Blocks.DIRT, Blocks.HALF_GRASS));
        assertFalse(opens(hill, Blocks.DIRT, Blocks.DIRT, Blocks.DIRT), "rises");
        assertFalse(opens(FLOOR, Blocks.CASTLE_WALL), "closes");
        assertFalse(opens(FLOOR), "a hole closes a tile too");

        var bridge = List.of(Blocks.DIRT, Blocks.AIR, Blocks.DIRT);
        assertTrue(opens(bridge, Blocks.DIRT), "the bridge falls");
        assertFalse(opens(bridge, Blocks.DIRT, Blocks.DIRT, Blocks.DIRT), "fills the way under it");
        assertFalse(opens(FLOOR, Blocks.DIRT, Blocks.AIR, Blocks.DIRT), "a roof is a block where there was none");
        assertFalse(opens(bridge, Blocks.AIR, Blocks.AIR, Blocks.DIRT), "takes the floor under the bridge");
    }
}
