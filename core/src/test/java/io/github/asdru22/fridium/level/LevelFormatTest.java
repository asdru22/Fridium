package io.github.asdru22.fridium.level;

import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.decos.Decos;
import io.github.asdru22.fridium.content.enemies.Enemies;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

class LevelFormatTest {
    @Test
    void testRoomSurvivesARoundTrip() {
        var level = Level.testRoom();
        for (var text : List.of(LevelFormat.write(level), LevelFormat.writeCompact(level))) {
            var read = LevelFormat.read(text);
            assertEquals(level.width(), read.width());
            assertEquals(level.height(), read.height());
            for (int f = 0; f < level.width(); f++) {
                for (int g = 0; g < level.height(); g++) {
                    assertEquals(level.column(f, g), read.column(f, g), f + "," + g);
                    assertEquals(level.top(f, g), read.top(f, g));
                    assertEquals(level.solid(f, g), read.solid(f, g));
                }
            }
            assertEquals(level.markers(), read.markers());
            assertEquals(level.pool(Level.PARSED_POOL).entries(), read.pool(Level.PARSED_POOL).entries());
        }
    }

    @Test
    void decosSurviveARoundTripWithoutChangingTheGround() {
        var level = LevelFormat.read("""
            {"width": 2, "height": 1, "tiles": ["", "grass", "grass_path_we"], "rows": [[1, 2]],
             "decos": ["", "shrub"], "decoRows": [[0, 1]],
             "markers": [{"kind": "hero", "f": 0, "g": 0}]}""");
        var read = LevelFormat.read(LevelFormat.write(level));
        assertNull(read.deco(0, 0));
        assertSame(Decos.SHRUB, read.deco(1, 0));
        assertEquals(List.of(Blocks.GRASS_PATH_WE), read.column(1, 0));
        assertFalse(read.solid(1, 0));
        assertEquals(Level.FLOOR_H, read.top(1, 0));
    }

    @Test
    void parsedTilesKeepTheirHeights() {
        var level = Level.parse("#.1a", "P..b");
        assertTrue(level.solid(0, 1));
        assertEquals(Level.FLOOR_H + Level.WALL_BLOCKS, level.top(0, 1));
        assertEquals(Level.FLOOR_H, level.top(1, 1));
        assertEquals(Level.FLOOR_H + 1, level.top(2, 1));
        assertEquals(Level.FLOOR_H + 0.5f, level.top(3, 1));
        assertEquals(Level.FLOOR_H + 1.5f, level.top(3, 0));
        assertEquals(List.of(Blocks.DIRT, Blocks.HALF_GRASS), level.column(3, 1));
        assertEquals(1.5f, level.maxBlocks());
    }

    @Test
    void holesAreSolid() {
        var level = LevelFormat.read("""
            {"width": 2, "height": 1, "tiles": ["", "grass"], "rows": [[1, 0]],
             "markers": [{"kind": "hero", "f": 0, "g": 0}]}""");
        assertFalse(level.solid(0, 0));
        assertTrue(level.solid(1, 0));
        assertEquals(0, level.top(1, 0));
    }

    @Test
    void badMapsAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> LevelFormat.read("not json"));
        // No hero spawn.
        assertThrows(IllegalArgumentException.class, () -> LevelFormat.read("""
            {"width": 1, "height": 1, "tiles": ["grass"], "rows": [[0]]}"""));
        // A mob marker naming a pool the level lacks.
        assertThrows(IllegalArgumentException.class, () -> LevelFormat.read("""
            {"width": 2, "height": 1, "tiles": ["grass"], "rows": [[0, 0]],
             "markers": [{"kind": "hero", "f": 0, "g": 0}, {"kind": "mob", "f": 1, "g": 0, "pool": "nope"}]}"""));
        // Something on a half block.
        assertThrows(IllegalArgumentException.class, () -> LevelFormat.read("""
            {"width": 1, "height": 1, "tiles": ["half_grass grass"], "rows": [[0]],
             "markers": [{"kind": "hero", "f": 0, "g": 0}]}"""));
        assertThrows(IllegalArgumentException.class, () -> LevelFormat.read("""
            {"width": 1, "height": 1, "tiles": ["lava"], "rows": [[0]], "markers": [{"kind": "hero", "f": 0, "g": 0}]}"""));
        // A number missing from the palette.
        assertThrows(IllegalArgumentException.class, () -> LevelFormat.read("""
            {"width": 1, "height": 1, "tiles": ["grass"], "rows": [[3]], "markers": [{"kind": "hero", "f": 0, "g": 0}]}"""));
        // A deco over a hole.
        assertThrows(IllegalArgumentException.class, () -> LevelFormat.read("""
            {"width": 2, "height": 1, "tiles": ["", "grass"], "rows": [[1, 0]],
             "markers": [{"kind": "hero", "f": 0, "g": 0}], "decos": ["", "bush"], "decoRows": [[0, 1]]}"""));
    }

    @Test
    void poolsRollTheirMobsByWeight() {
        var pool = new SpawnPool("orcs", List.of(new SpawnPool.Entry(Enemies.ORC, 3)));
        var rng = new SplittableRandom(1);
        for (int i = 0; i < 10; i++) assertSame(Enemies.ORC, pool.roll(rng));
        assertThrows(IllegalArgumentException.class, () -> new SpawnPool("empty", List.of()));
    }
}
