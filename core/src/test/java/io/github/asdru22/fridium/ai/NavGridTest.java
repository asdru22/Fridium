package io.github.asdru22.fridium.ai;

import org.junit.jupiter.api.Test;
import io.github.asdru22.fridium.content.level.Level;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NavGridTest {
    private static final float CLIMB = 0.5f;

    private final NavGrid grid = NavGrid.of(Level.parse(
        "....",
        "....",
        "P..."));

    @Test
    void thereIsRoomOnOpenFloorUpToTheEdge() {
        assertTrue(grid.roomAt(1, 1, CLIMB));
        assertTrue(grid.roomAt(0, 0, CLIMB));
        assertTrue(grid.roomAt(3, 2, CLIMB));
    }

    /**
     * Just past an edge a footprint still covers tiles of the grid, while the tile it stands on has none.
     */
    @Test
    void thereIsNoRoomJustPastAnyEdge() {
        for (float g = -0.6f; g <= 2.6f; g += 0.4f) {
            assertFalse(grid.roomAt(-0.6f, g, CLIMB));
            assertFalse(grid.roomAt(3.6f, g, CLIMB));
        }
        for (float f = -0.6f; f <= 3.6f; f += 0.4f) {
            assertFalse(grid.roomAt(f, -0.6f, CLIMB));
            assertFalse(grid.roomAt(f, 2.6f, CLIMB));
        }
    }

    @Test
    void nobodyStepsInFromOutside() {
        assertFalse(grid.canStep(-1, 0, 0, 0, CLIMB));
        assertFalse(grid.canStep(3, 3, 3, 2, CLIMB));
        assertTrue(grid.canStep(1, 0, 0, 0, CLIMB));
    }
}
