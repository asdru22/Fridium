package io.github.asdru22.fridium.systems.render.world;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.IsoView;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.render.AreaIndicatorComponent;
import io.github.asdru22.fridium.components.render.RushLaneComponent;
import io.github.asdru22.fridium.components.render.SlamAreaComponent;
import io.github.asdru22.fridium.content.blocks.BlockDef;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.physics.Ground;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ShadowQueueTest {
    private static final int SIZE = 7;
    /**
     * Two blocks, so what lies on them goes to the sorted queue the test reads.
     */
    private static final List<BlockDef> LAND = List.of(Blocks.DIRT, Blocks.GRASS);

    @Test
    void aRingInsideTheMapIsDrawnWhole() {
        assertEquals(Set.of(List.of(ShadowQueue.NO_TILE, ShadowQueue.NO_TILE)), ring(land().build(), 3, 3, 2));
    }

    @Test
    void aRingIsCutOffAtTheMapsBounds() {
        var tiles = ring(land().build(), 0, 3, 1);
        assertEquals(Set.of(List.of(0, 2), List.of(0, 3), List.of(0, 4), List.of(1, 2), List.of(1, 3), List.of(1, 4)),
            tiles);
    }

    @Test
    void aRingIsCutOffOverHolesAndInvisibleWalls() {
        var level = land().column(4, 3, List.of()).column(2, 3, List.of(Blocks.BARRIER, Blocks.BARRIER)).build();
        var tiles = ring(level, 3, 3, 1);
        assertEquals(7, tiles.size());
        assertFalse(tiles.contains(List.of(4, 3)), "hole");
        assertFalse(tiles.contains(List.of(2, 3)), "invisible wall");
    }

    @Test
    void aRushsLaneCoversWhatItHitsAndNoWall() {
        // On the row g = 3, a wall at its end and a hole beside it.
        var level = land().column(5, 3, List.of(Blocks.DIRT, Blocks.GRASS, Blocks.ROCK))
            .column(3, 4, List.of()).build();
        var tiles = lane(level, 1);
        for (int f = 1; f <= 4; f++) assertTrue(tiles.contains(List.of(f, 3)), "tile " + f);
        // Half a tile to each side reaches the next rows.
        assertTrue(tiles.contains(List.of(2, 2)));
        assertTrue(tiles.contains(List.of(2, 4)));
        assertFalse(tiles.contains(List.of(3, 4)), "hole");
        assertFalse(tiles.contains(List.of(5, 3)), "wall");
        assertFalse(tiles.contains(List.of(0, 3)), "behind the mob");
        assertEquals(tiles, lane(level, 0), "all of it shows before the mob is wound up");
    }

    @Test
    void aSlamsAreaLeavesFreeWhatHasCover() {
        // The mob in the middle, a pillar next to it, a hole on the other side.
        var level = land().column(4, 3, List.of(Blocks.DIRT, Blocks.GRASS, Blocks.PILLAR, Blocks.PILLAR))
            .column(1, 3, List.of()).build();
        for (float charge : new float[]{0, 0.5f, 1}) {
            var raised = new ArrayList<WorldDrawable>();
            var area = new SlamAreaComponent();
            area.radius = 3;
            area.charge = charge;
            new ShadowQueue(level, IsoView.of(level), raised).slam(new Vector3(3, 3, 2), area);
            var tiles = tiles(raised);
            for (var at : List.of(List.of(3, 3), List.of(3, 5), List.of(3, 1), List.of(2, 3), List.of(4, 4)))
                assertTrue(tiles.contains(at), at + "");
            assertFalse(tiles.contains(List.of(4, 3)), "the pillar");
            assertFalse(tiles.contains(List.of(5, 3)), "behind it");
            assertFalse(tiles.contains(List.of(6, 3)), "far behind it");
            assertFalse(tiles.contains(List.of(1, 3)), "hole");
            assertFalse(tiles.contains(List.of(6, 6)), "too far");
        }
    }

    @Test
    void anElectricFieldCoversTheGroundInsideButNoWallOrHole() {
        var open = land().build();
        var level = land().column(3, 2, List.of(Blocks.DIRT, Blocks.GRASS, Blocks.ROCK)).column(3, 3, List.of()).build();
        // Shot either way round.
        for (var corners : List.of(
            List.of(new Vector3(1, 1, 2), new Vector3(5, 1, 2), new Vector3(3, 5, 2), new Vector3(1, 1, 2)),
            List.of(new Vector3(3, 5, 2), new Vector3(5, 1, 2), new Vector3(1, 1, 2), new Vector3(3, 5, 2)))) {
            var raised = new ArrayList<WorldDrawable>();
            new ShadowQueue(open, IsoView.of(open), raised).field(corners);
            assertEquals(8, raised.stream().mapToDouble(d -> area(((PreviewDraw) d).polygon())).sum(), 1e-3,
                "all of the triangle, once");

            raised.clear();
            new ShadowQueue(level, IsoView.of(level), raised).field(corners);
            var tiles = tiles(raised);
            assertTrue(tiles.contains(List.of(3, 1)));
            assertTrue(tiles.contains(List.of(3, 4)));
            assertFalse(tiles.contains(List.of(3, 2)), "wall");
            assertFalse(tiles.contains(List.of(3, 3)), "hole");
        }
    }

    private static double area(float[] polygon) {
        double twice = 0;
        for (int i = 0; i < polygon.length; i += 2) {
            int j = (i + 2) % polygon.length;
            twice += polygon[i] * polygon[j + 1] - polygon[j] * polygon[i + 1];
        }
        return Math.abs(twice) / 2;
    }

    /**
     * The tiles the lane of a mob at (1, 3) that stops at (4.25, 3) is drawn on, wound up by {@code charge}.
     */
    private static Set<List<Integer>> lane(Level level, float charge) {
        var raised = new ArrayList<WorldDrawable>();
        var lane = new RushLaneComponent();
        lane.end.set(4.25f, 3, 2);
        lane.halfWidth = 0.6f;
        lane.charge = charge;
        new ShadowQueue(level, IsoView.of(level), raised).lane(new Vector3(1, 3, 2), lane);
        return tiles(raised);
    }

    /**
     * The tiles the middle of each piece of {@code raised} is on.
     */
    private static Set<List<Integer>> tiles(List<WorldDrawable> raised) {
        var tiles = new HashSet<List<Integer>>();
        for (var d : raised) {
            var poly = ((PreviewDraw) d).polygon();
            float f = 0, g = 0;
            for (int i = 0; i < poly.length; i += 2) {
                f += poly[i] * 2 / poly.length;
                g += poly[i + 1] * 2 / poly.length;
            }
            tiles.add(List.of(Ground.tile(f), Ground.tile(g)));
        }
        return tiles;
    }

    private static Level.Builder land() {
        var b = Level.builder(SIZE, SIZE);
        for (int f = 0; f < SIZE; f++) for (int g = 0; g < SIZE; g++) b.column(f, g, LAND);
        return b;
    }

    /**
     * The tiles a ring standing at (f, g) is drawn on.
     */
    private static Set<List<Integer>> ring(Level level, float f, float g, float radius) {
        var raised = new ArrayList<WorldDrawable>();
        var ring = new AreaIndicatorComponent();
        ring.area.radius = radius;
        new ShadowQueue(level, IsoView.of(level), raised).indicator(ring, new TransformComponent(f, g, 2));
        var tiles = new HashSet<List<Integer>>();
        for (var d : raised) {
            var piece = (IndicatorDraw) d;
            assertTrue(tiles.add(List.of(piece.tileF(), piece.tileG())), "one piece per tile");
        }
        return tiles;
    }
}
