package io.github.asdru22.fridium.editor;

import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.decos.Decos;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.level.Marker;
import io.github.asdru22.fridium.level.MarkerKind;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EditorMapTest {
    @Test
    void editedTutorialSavesTheSameLevel() {
        var tutorial = Level.tutorial();
        var level = EditorMap.of(tutorial).toLevel();
        assertEquals(tutorial.width(), level.width());
        assertEquals(tutorial.height(), level.height());
        for (int f = 0; f < level.width(); f++)
            for (int g = 0; g < level.height(); g++) assertEquals(tutorial.column(f, g), level.column(f, g));
        assertEquals(tutorial.markers().size(), level.markers().size());
    }

    @Test
    void halfBlocksTopTheirStack() {
        var map = EditorMap.blank();
        int f = 16, g = 16;
        assertTrue(map.place(f, g, Blocks.HALF_GRASS));
        assertFalse(map.place(f, g, Blocks.DIRT));
        assertEquals(1.5f, map.top(f, g));
        assertTrue(map.breakTop(f, g));
        assertTrue(map.breakTop(f, g));
        assertFalse(map.breakTop(f, g));
        assertEquals(0, map.top(f, g));
    }

    @Test
    void decosSitOnBlocksAndGoWithTheLast() {
        var map = EditorMap.blank();
        int f = 16, g = 16;
        assertFalse(map.decorate(0, 0, Decos.BUSH));
        assertTrue(map.decorate(f, g, Decos.BUSH));
        assertFalse(map.decorate(f, g, Decos.BUSH));
        assertTrue(map.place(f, g, Blocks.DIRT));
        assertSame(Decos.BUSH, map.deco(f, g));
        assertEquals(2, map.top(f, g));
        assertTrue(map.breakTop(f, g));
        assertSame(Decos.BUSH, map.deco(f, g));
        assertTrue(map.breakTop(f, g));
        assertNull(map.deco(f, g));
    }

    @Test
    void savingNeedsAHeroAndUsablePools() {
        var map = EditorMap.blank();
        var error = assertThrows(IllegalArgumentException.class, map::toLevel);
        assertTrue(error.getMessage().contains("hero"));
        assertTrue(map.mark(new Marker(MarkerKind.HERO, 10, 10, null)));

        assertFalse(map.mark(new Marker(MarkerKind.MOB, 11, 11, "pool1")), "no such pool yet");
        var pool = map.addPool();
        assertTrue(map.mark(new Marker(MarkerKind.MOB, 11, 11, pool)));
        assertThrows(IllegalArgumentException.class, map::toLevel, "the pool has no mob");
        assertFalse(map.removePool(pool), "a marker uses it");

        map.weight(pool, Enemies.ORC, 2);
        var level = map.toLevel();
        // Trimmed to the 16x16 floor.
        assertEquals(16, level.width());
        assertEquals(List.of(new Marker(MarkerKind.MOB, 3, 3, pool)), level.markers(MarkerKind.MOB));
        assertEquals(2, level.pool(pool).entries().getFirst().weight());
    }

    @Test
    void markersOverHolesAreRefused() {
        var map = EditorMap.blank();
        map.mark(new Marker(MarkerKind.HERO, 10, 10, null));
        map.breakTop(10, 10);
        assertThrows(IllegalArgumentException.class, map::toLevel);
    }
}
