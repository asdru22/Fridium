package io.github.asdru22.fridium.editor;

import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.decos.Decos;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.LevelFormat;
import io.github.asdru22.fridium.content.level.Marker;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.content.level.RoomPlacement;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EditorMapTest {
    @Test
    void editedTestRoomSavesTheSameLevel() {
        var testRoom = Level.testRoom();
        var level = EditorMap.of(testRoom).toLevel();
        assertEquals(testRoom.width(), level.width());
        assertEquals(testRoom.height(), level.height());
        for (int f = 0; f < level.width(); f++)
            for (int g = 0; g < level.height(); g++) assertEquals(testRoom.column(f, g), level.column(f, g));
        assertEquals(testRoom.markers().size(), level.markers().size());
    }

    @Test
    void turnedMarkersKeepTheirTurnThroughEditing() {
        var level = Level.builder(2, 1).column(0, 0, List.of(Blocks.GRASS)).column(1, 0, List.of(Blocks.GRASS))
            .mark(new Marker(MarkerKind.HERO, 0, 0))
            .mark(new Marker(MarkerKind.DOOR, 1, 0, Level.PARSED_DOOR, 2))
            .build();
        var edited = EditorMap.of(level);
        assertTrue(edited.markers().stream().anyMatch(m -> m.kind() == MarkerKind.DOOR && m.turn() == 2));
        assertEquals(2, edited.toLevel().markers(MarkerKind.DOOR).getFirst().turn());
    }

    @Test
    void theRoomPlacementSurvivesUndo() {
        var map = EditorMap.blank();
        var placed = new RoomPlacement(RoomPlacement.Slot.CAMPFIRE, 2, 2, 1);
        map.placement(placed);
        var before = map.snapshot();
        map.placement(null);
        map.restore(before);
        assertEquals(placed, map.placement());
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
    void savingNeedsNoHeroButUsablePools() {
        var map = EditorMap.blank();
        assertNotNull(map.toLevel(), "doors or the floor stand in for hero spawns");
        assertTrue(map.mark(new Marker(MarkerKind.HERO, 10, 10)));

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
    void breakingUnderOthersLeavesAirAndTheyFloat() {
        var map = EditorMap.blank();
        int f = 16, g = 16;
        map.place(f, g, Blocks.DIRT);
        map.place(f, g, Blocks.WALL);
        assertTrue(map.breakAt(f, g, 1));
        assertEquals(List.of(Blocks.GRASS, Blocks.AIR, Blocks.WALL), map.stack(f, g));
        assertEquals(3, map.top(f, g));
        assertFalse(map.breakAt(f, g, 1), "air is not a block to break");

        assertTrue(Float.isNaN(map.landing(f, g, 1, Blocks.HALF_GRASS)), "a half block never goes under others");
        assertEquals(1, map.landing(f, g, 1, Blocks.DIRT));
        assertTrue(map.placeAt(f, g, 1, Blocks.DIRT));
        assertEquals(List.of(Blocks.GRASS, Blocks.DIRT, Blocks.WALL), map.stack(f, g));

        assertTrue(map.breakAt(f, g, 1));
        assertTrue(map.breakTop(f, g), "the air under the top goes with it");
        assertEquals(List.of(Blocks.GRASS), map.stack(f, g));
    }

    @Test
    void placingBesideAFloatingBlockFloatsToo() {
        var map = EditorMap.blank();
        int f = 0, g = 0;
        assertEquals(2, map.landing(f, g, 2, Blocks.DIRT));
        assertTrue(map.placeAt(f, g, 2, Blocks.DIRT));
        assertEquals(List.of(Blocks.AIR, Blocks.AIR, Blocks.DIRT), map.stack(f, g));
        assertEquals(3, map.top(f, g));
        assertTrue(Float.isNaN(map.landing(f, g, EditorMap.MAX_STACK, Blocks.DIRT)));
    }

    @Test
    void floatingBlocksSurviveSaving() {
        var map = EditorMap.blank();
        int f = 16, g = 16;
        map.mark(new Marker(MarkerKind.HERO, 10, 10));
        map.place(f, g, Blocks.DIRT);
        map.breakAt(f, g, 0);
        var level = map.toLevel();
        var read = LevelFormat.read(LevelFormat.writeCompact(level));
        assertEquals(List.of(Blocks.AIR, Blocks.DIRT), read.column(8, 8));
        assertEquals(2, read.top(8, 8));
    }

    @Test
    void markersUnderBarriersAreRefused() {
        var map = EditorMap.blank();
        map.mark(new Marker(MarkerKind.HERO, 10, 10));
        map.toLevel();
        map.place(10, 10, Blocks.BARRIER);
        assertThrows(IllegalArgumentException.class, map::toLevel);
    }

    @Test
    void markersOverHolesAreRefused() {
        var map = EditorMap.blank();
        map.mark(new Marker(MarkerKind.HERO, 10, 10));
        map.breakTop(10, 10);
        assertThrows(IllegalArgumentException.class, map::toLevel);
    }
}
