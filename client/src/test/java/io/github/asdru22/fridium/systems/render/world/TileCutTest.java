package io.github.asdru22.fridium.systems.render.world;

import io.github.asdru22.fridium.IsoView;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TileCutTest {
    private static final float[] TRIANGLE = {0.2f, 0.3f, 3.7f, 1.1f, 1.4f, 4.2f};

    private final IsoView view = new IsoView(2, 2);
    private final TileCut cut = new TileCut(view);

    private static float area(List<float[]> parts) {
        float sum = 0;
        for (var polygon : parts) {
            float twice = 0;
            for (int i = 0; i < polygon.length; i += 2) {
                int j = (i + 2) % polygon.length;
                twice += polygon[i] * polygon[j + 1] - polygon[j] * polygon[i + 1];
            }
            sum += Math.abs(twice) / 2;
        }
        return sum;
    }

    /**
     * Of the triangle on all tiles it may reach.
     */
    private float areaOfParts() {
        float sum = 0;
        for (int f = -1; f <= 5; f++) for (int g = -1; g <= 5; g++) sum += area(cut.cut(TRIANGLE, f, g));
        return sum;
    }

    @Test
    void aShapeWithinTheTileKeepsItsArea() {
        var triangle = new float[]{1.8f, 2.9f, 2.2f, 2.8f, 2, 3.2f};
        assertEquals(area(List.of(triangle)), area(cut.cut(triangle, 2, 3)), 1e-4);
    }

    @Test
    void nothingIsLeftOnATileItDoesNotReach() {
        assertTrue(cut.cut(new float[]{1.8f, 2.9f, 2.3f, 2.8f, 2, 3.4f}, 5, 3).isEmpty());
    }

    @Test
    void thePartsAddUpToTheShapeHoweverTheViewIsTurned() {
        float whole = area(List.of(TRIANGLE));
        assertEquals(whole, areaOfParts(), 1e-3);
        view.turn(1);
        view.update(0.1f);
        assertTrue(view.turning());
        assertEquals(whole, areaOfParts(), 1e-3);
        view.update(1);
        assertEquals(whole, areaOfParts(), 1e-3);
    }
}
