package io.github.asdru22.fridium.screens.splash;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

class CornerPatternTest {
    private static final int HALF = 10, ROW = 17;
    private final CornerPattern pattern = new CornerPattern(CornerPattern.TOP_RIGHT, HALF, ROW);

    @Test
    void nothingAtTheStartAndEverythingAtTheEnd() {
        pattern.draw(0, (stroke, visible) -> fail());
        var lines = new HashMap<Stroke, Float>();
        pattern.draw(1, lines::put);
        // Three lines to its middle are each cell's own; neighbours may share the others.
        int cells = Arrays.stream(CornerPattern.TOP_RIGHT).map(last -> last + 1).sum();
        assertTrue(lines.size() > 3 * cells);
        for (float visible : lines.values()) assertEquals(1, visible, 1e-3f);
    }

    @Test
    void cellsFurtherInAreDrawnOverTheOthers() {
        var last = new float[1];
        pattern.draw(0.5f, (stroke, visible) -> {
            assertTrue(visible >= last[0]);
            last[0] = visible;
        });
        assertFalse(last[0] < 1);
    }

    @Test
    void cellsStandOnTheLattice() {
        // Each line that joins two lattice points: they take turns by half a triangle from row to row.
        pattern.draw(1, (stroke, visible) -> {
            if (stroke.y1() % ROW != 0) return;
            assertEquals(0, (stroke.x1() / HALF + stroke.y1() / ROW) % 2, 1e-3f);
        });
    }
}
