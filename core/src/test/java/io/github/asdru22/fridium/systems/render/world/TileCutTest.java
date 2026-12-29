package io.github.asdru22.fridium.systems.render.world;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class TileCutTest {
    private static float area(float[] polygon) {
        float twice = 0;
        for (int i = 0; i < polygon.length; i += 2) {
            int j = (i + 2) % polygon.length;
            twice += polygon[i] * polygon[j + 1] - polygon[j] * polygon[i + 1];
        }
        return Math.abs(twice) / 2;
    }

    @Test
    void aShapeWithinTheTileStaysWhole() {
        var triangle = new float[]{1.8f, 2.9f, 2.3f, 2.8f, 2, 3.4f};
        assertArrayEquals(triangle, TileCut.cut(triangle, 2, 3));
    }

    @Test
    void nothingIsLeftOnATileItDoesNotReach() {
        assertEquals(0, TileCut.cut(new float[]{1.8f, 2.9f, 2.3f, 2.8f, 2, 3.4f}, 5, 3).length);
    }

    @Test
    void thePartsAddUpToTheShape() {
        var triangle = new float[]{0.2f, 0.3f, 3.7f, 1.1f, 1.4f, 4.2f};
        float sum = 0;
        for (int f = 0; f <= 4; f++) for (int g = 0; g <= 4; g++) sum += area(TileCut.cut(triangle, f, g));
        assertEquals(area(triangle), sum, 1e-3);
    }
}
