package io.github.asdru22.fridium.systems.render;

import io.github.asdru22.fridium.IsoView;
import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.render.AreaIndicatorComponent;
import io.github.asdru22.fridium.content.blocks.BlockDef;
import io.github.asdru22.fridium.content.blocks.Blocks;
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
