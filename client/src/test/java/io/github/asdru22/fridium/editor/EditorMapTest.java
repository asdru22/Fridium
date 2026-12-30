package io.github.asdru22.fridium.editor;

import io.github.asdru22.fridium.content.blocks.BlockState;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.LevelFormat;
import io.github.asdru22.fridium.content.level.Marker;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.content.level.PlacedProp;
import io.github.asdru22.fridium.content.level.RoomPlacement;
import io.github.asdru22.fridium.content.props.Props;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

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
        assertEquals(testRoom.props().size(), level.props().size());
    }

    @Test
    void turnedPropsKeepTheirTurnThroughEditing() {
        var level = Level.builder(2, 1).column(0, 0, Blocks.stack(Blocks.GRASS)).column(1, 0, Blocks.stack(Blocks.GRASS))
            .mark(new Marker(MarkerKind.HERO, 0, 0))
            .place(new PlacedProp(Props.DOOR, 1, 0, Level.PARSED_DOOR, 2))
            .build();
        var edited = EditorMap.of(level);
        assertTrue(edited.things().stream()
            .anyMatch(thing -> thing instanceof PlacedProp prop && prop.prop() == Props.DOOR && prop.turn() == 2));
        assertEquals(2, edited.toLevel().props(Props.DOOR).getFirst().turn());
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
        assertTrue(map.place(f, g, Blocks.HALF_GRASS.state()));
        assertFalse(map.place(f, g, Blocks.DIRT.state()));
        assertEquals(1.5f, map.top(f, g));
        assertTrue(map.breakTop(f, g));
        assertTrue(map.breakTop(f, g));
        assertFalse(map.breakTop(f, g));
        assertEquals(0, map.top(f, g));
    }

    @Test
    void plantsLieOnABlockAndGoWithIt() {
        var map = EditorMap.blank();
        int f = 16, g = 16;
        assertFalse(map.place(0, 0, Blocks.BUSH.state()), "over a hole");
        assertTrue(map.place(f, g, Blocks.BUSH.state()));
        assertFalse(map.place(f, g, Blocks.BUSH.state()), "there already");
        assertEquals(1, map.top(f, g));
        assertTrue(map.breakAt(f, g, 1));
        assertEquals(Blocks.stack(Blocks.GRASS), map.stack(f, g), "taken off alone");

        map.place(f, g, Blocks.HALF_GRASS.state());
        assertTrue(map.place(f, g, Blocks.BUSH.state()), "on a half block too");
        assertEquals(1.5f, map.top(f, g));
        assertTrue(map.breakAt(f, g, 1), "the block under it");
        assertEquals(Blocks.stack(Blocks.GRASS), map.stack(f, g));

        map.place(f, g, Blocks.BUSH.state());
        assertTrue(map.breakAt(f, g, 0));
        assertEquals(List.of(), map.stack(f, g));
    }

    @Test
    void whateverIsPutOnAPlantTakesItsPlace() {
        var map = EditorMap.blank();
        int f = 16, g = 16;
        map.place(f, g, Blocks.BUSH.state());
        assertEquals(1, map.landing(f, g, 1, Blocks.SHRUB));
        assertTrue(map.placeAt(f, g, 1, Blocks.SHRUB.state()));
        assertEquals(Blocks.stack(Blocks.GRASS, Blocks.SHRUB), map.stack(f, g));
        assertEquals(1, map.landing(f, g, 1, Blocks.DIRT));
        assertTrue(map.placeAt(f, g, 1, Blocks.DIRT.state()));
        assertEquals(Blocks.stack(Blocks.GRASS, Blocks.DIRT), map.stack(f, g));

        map.place(f, g, Blocks.BUSH.state());
        assertEquals(4, map.landing(f, g, 4, Blocks.DIRT), "floating two above it");
        assertTrue(map.placeAt(f, g, 4, Blocks.DIRT.state()));
        assertEquals(Blocks.stack(Blocks.GRASS, Blocks.DIRT, Blocks.AIR, Blocks.AIR, Blocks.DIRT), map.stack(f, g));
        assertNotNull(map.toLevel());
    }

    @Test
    void aPlantNeverFloats() {
        var map = EditorMap.blank();
        int f = 16, g = 16;
        assertEquals(1, map.landing(f, g, 3, Blocks.BUSH), "it falls to the ground");
        assertTrue(Float.isNaN(map.landing(0, 0, 3, Blocks.BUSH)));
        map.placeAt(f, g, 3, Blocks.DIRT.state());
        assertTrue(Float.isNaN(map.landing(f, g, 1, Blocks.BUSH)), "nor goes under others");
    }

    @Test
    void aClickOnAPlantMeansItsOwnPlace() {
        var map = EditorMap.blank();
        int f = 16, g = 16;
        assertEquals(1, target(f, g, 0, BlockPicker.Face.TOP).slot(map));
        map.place(f, g, Blocks.BUSH.state());
        assertEquals(1, target(f, g, 1, BlockPicker.Face.TOP).slot(map));
        assertEquals(0, target(f, g, 0, BlockPicker.Face.LEFT).slot(map));
        assertEquals(0, target(0, 0, -1, BlockPicker.Face.TOP).slot(map), "on the ground of a hole");
    }

    private static Tool.Target target(int f, int g, int index, BlockPicker.Face face) {
        return new Tool.Target(new BlockPicker.Hit(f, g, index, face), f, g, Map.of(), 0, 0);
    }

    @Test
    void savingNeedsNoHeroButUsablePools() {
        var map = EditorMap.blank();
        assertNotNull(map.toLevel(), "doors or the floor stand in for hero spawns");
        assertTrue(map.put(new Marker(MarkerKind.HERO, 10, 10)));

        assertFalse(map.put(new Marker(MarkerKind.MOB, 11, 11, "pool1")), "no such pool yet");
        var pool = map.addPool();
        assertTrue(map.put(new Marker(MarkerKind.MOB, 11, 11, pool)));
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
        map.place(f, g, Blocks.DIRT.state());
        map.place(f, g, Blocks.WALL.state());
        assertTrue(map.breakAt(f, g, 1));
        assertEquals(Blocks.stack(Blocks.GRASS, Blocks.AIR, Blocks.WALL), map.stack(f, g));
        assertEquals(3, map.top(f, g));
        assertFalse(map.breakAt(f, g, 1), "air is not a block to break");

        assertTrue(Float.isNaN(map.landing(f, g, 1, Blocks.HALF_GRASS)), "a half block never goes under others");
        assertEquals(1, map.landing(f, g, 1, Blocks.DIRT));
        assertTrue(map.placeAt(f, g, 1, Blocks.DIRT.state()));
        assertEquals(Blocks.stack(Blocks.GRASS, Blocks.DIRT, Blocks.WALL), map.stack(f, g));

        assertTrue(map.breakAt(f, g, 1));
        assertTrue(map.breakTop(f, g), "the air under the top goes with it");
        assertEquals(Blocks.stack(Blocks.GRASS), map.stack(f, g));
    }

    @Test
    void placingBesideAFloatingBlockFloatsToo() {
        var map = EditorMap.blank();
        int f = 0, g = 0;
        assertEquals(2, map.landing(f, g, 2, Blocks.DIRT));
        assertTrue(map.placeAt(f, g, 2, Blocks.DIRT.state()));
        assertEquals(Blocks.stack(Blocks.AIR, Blocks.AIR, Blocks.DIRT), map.stack(f, g));
        assertEquals(3, map.top(f, g));
        assertTrue(Float.isNaN(map.landing(f, g, EditorMap.MAX_STACK, Blocks.DIRT)));
    }

    @Test
    void aPathBetweenTwoOthersJoinsThemAndTakingItAwayPartsThem() {
        var map = EditorMap.blank();
        // Along f, which the edges s and n are on.
        assertTrue(map.placeAt(10, 10, 1, path("ns")));
        assertTrue(map.placeAt(12, 10, 1, path("ns")));
        assertPaths(map, 10, "ns", null, "ns");

        var apart = map.snapshot();
        assertSame(path("ns"), map.joined(11, 10, 1, path("we")), "shown before it is put down");
        assertTrue(map.placeAt(11, 10, 1, path("we")));
        assertPaths(map, 10, "n", "ns", "s");

        var joined = map.snapshot();
        assertTrue(map.breakAt(11, 10, 1));
        assertPaths(map, 10, "ns", null, "ns");
        map.restore(joined);
        assertPaths(map, 10, "n", "ns", "s");
        map.restore(apart);
        assertPaths(map, 10, "ns", null, "ns");
    }

    @Test
    void pathsJoinOnEverySideAndLieStraightAlone() {
        var map = EditorMap.blank();
        assertTrue(map.placeAt(10, 10, 1, path("we")));
        assertSame(path("we"), map.stack(10, 10).get(1), "as it was turned, with nothing beside it");
        map.placeAt(11, 10, 1, path("ns"));
        map.placeAt(10, 9, 1, path("ns"));
        assertSame(path("ne"), map.stack(10, 10).get(1));
        map.placeAt(9, 10, 1, path("ns"));
        map.placeAt(10, 11, 1, path("ns"));
        assertSame(path("nesw"), map.stack(10, 10).get(1));
        assertSame(path("e"), map.stack(10, 11).get(1));

        map.breakTop(11, 10);
        map.breakTop(9, 10);
        map.breakTop(10, 9);
        assertSame(path("w"), map.stack(10, 10).get(1));
        map.breakTop(10, 11);
        assertSame(path("we"), map.stack(10, 10).get(1), "left alone it lies the way it led");
    }

    @Test
    void pathsJoinOnlyAtTheirOwnHeightAndInGapsToo() {
        var map = EditorMap.blank();
        map.placeAt(10, 10, 1, path("ns"));
        map.placeAt(10, 11, 2, path("ns"));
        assertSame(path("ns"), map.stack(10, 10).get(1));
        assertSame(path("ns"), map.stack(10, 11).get(2));

        assertTrue(map.placeAt(10, 11, 1, path("ns")), "into the gap under it");
        assertSame(path("w"), map.stack(10, 10).get(1));
        assertSame(path("e"), map.stack(10, 11).get(1));
        assertSame(path("ns"), map.stack(10, 11).get(2));
        assertTrue(map.breakAt(10, 11, 1), "out from under it");
        assertSame(path("we"), map.stack(10, 10).get(1));
    }

    @Test
    void pathsJoinABridgeThatPointsAtThem() {
        var map = EditorMap.blank();
        map.placeAt(10, 10, 1, path("we"));
        map.placeAt(11, 10, 1, Blocks.BRIDGE.state("we"));
        assertSame(path("we"), map.stack(10, 10).get(1), "it passes by");
        assertSame(Blocks.BRIDGE.state("we"), map.stack(11, 10).get(1));

        map.breakTop(11, 10);
        map.placeAt(11, 10, 1, Blocks.BRIDGE.state("ns"));
        assertSame(path("n"), map.stack(10, 10).get(1));
        assertSame(Blocks.BRIDGE.state("ns"), map.stack(11, 10).get(1), "a bridge stays as it was put down");
        map.breakTop(11, 10);
        assertSame(path("ns"), map.stack(10, 10).get(1));
    }

    /**
     * Somebody may have left two paths side by side apart on purpose, or have one lead nowhere.
     */
    @Test
    void openingAMapAndBuildingElseOnItLeavesItsPathsAsSaved() {
        var level = Level.builder(3, 1).column(0, 0, List.of(path("nesw"))).column(1, 0, List.of(path("we")))
            .column(2, 0, Blocks.stack(Blocks.GRASS)).build();
        var map = EditorMap.of(level);
        int f = (map.width() - 3) / 2, g = (map.height() - 1) / 2;
        assertTrue(map.placeAt(f + 2, g, 1, Blocks.ROCK.state()));
        assertTrue(map.placeAt(f + 1, g + 1, 0, Blocks.GRASS.state()));
        assertTrue(map.breakTop(f + 2, g));
        assertTrue(map.breakTop(f + 2, g));
        assertEquals(level.column(0, 0), map.toLevel().column(0, 0));
        assertEquals(level.column(1, 0), map.toLevel().column(1, 0));
    }

    private static BlockState path(String edges) {
        return Blocks.GRASS_PATH.state(edges);
    }

    /**
     * The paths on top of the floor from tile (f, 10) on along f, null for none.
     */
    private static void assertPaths(EditorMap map, int f, String... edges) {
        for (int i = 0; i < edges.length; i++) {
            var floor = Blocks.GRASS.state();
            assertEquals(edges[i] == null ? List.of(floor) : List.of(floor, path(edges[i])), map.stack(f + i, 10), "path " + i);
        }
    }

    @Test
    void floatingBlocksSurviveSaving() {
        var map = EditorMap.blank();
        int f = 16, g = 16;
        map.put(new Marker(MarkerKind.HERO, 10, 10));
        map.place(f, g, Blocks.DIRT.state());
        map.breakAt(f, g, 0);
        var level = map.toLevel();
        var read = LevelFormat.read(LevelFormat.writeCompact(level));
        assertEquals(Blocks.stack(Blocks.AIR, Blocks.DIRT), read.column(8, 8));
        assertEquals(2, read.top(8, 8));
    }

    @Test
    void markersUnderBarriersAreRefused() {
        var map = EditorMap.blank();
        map.put(new Marker(MarkerKind.HERO, 10, 10));
        map.toLevel();
        map.place(10, 10, Blocks.BARRIER.state());
        assertThrows(IllegalArgumentException.class, map::toLevel);
    }

    @Test
    void markersOverHolesAreRefused() {
        var map = EditorMap.blank();
        map.put(new Marker(MarkerKind.HERO, 10, 10));
        map.breakTop(10, 10);
        assertThrows(IllegalArgumentException.class, map::toLevel);
    }
}
