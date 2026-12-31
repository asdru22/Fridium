package io.github.asdru22.fridium.combat;

import com.badlogic.gdx.math.Intersector;
import com.badlogic.gdx.math.Vector2;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AttackShapeTest {
    private static final float RANGE = 3;

    private static void assertOutlineMatchesHits(AttackShape shape, Vector2 aim) {
        var outline = shape.outline(aim, RANGE);
        // Sample a grid; a point clearly inside the outline must be hit, one clearly outside must not.
        int inside = 0;
        for (float f = -4; f <= 4; f += 0.1f) {
            for (float g = -4; g <= 4; g += 0.1f) {
                boolean in = Intersector.isPointInPolygon(outline, 0, outline.length, f, g);
                boolean hit = shape.hits(new Vector2(f, g), 0, aim, RANGE, 0);
                if (in && distanceToEdge(outline, f, g) > 0.15f) {
                    inside++;
                    assertTrue(hit, "inside outline but not hit at " + f + "," + g);
                }
                if (!in && distanceToEdge(outline, f, g) > 0.15f)
                    assertFalse(hit, "outside outline but hit at " + f + "," + g);
            }
        }
        assertTrue(inside > 10);
    }

    private static float distanceToEdge(float[] poly, float x, float y) {
        float best = Float.MAX_VALUE;
        int n = poly.length / 2;
        var p = new Vector2(x, y);
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            var a = new Vector2(poly[2 * i], poly[2 * i + 1]);
            var b = new Vector2(poly[2 * j], poly[2 * j + 1]);
            var near = new Vector2();
            Intersector.nearestSegmentPoint(a, b, p, near);
            best = Math.min(best, near.dst(p));
        }
        return best;
    }

    @Test
    void arcOutlineMatchesWhatItHits() {
        assertOutlineMatchesHits(new AttackShape.Arc(90), new Vector2(1, 0));
        assertOutlineMatchesHits(new AttackShape.Arc(120), new Vector2(0, 1));
    }

    @Test
    void howHighATargetIsCountsTowardHowFarItIs() {
        var aim = new Vector2(1, 0);
        for (var shape : new AttackShape[]{new AttackShape.Arc(90), new AttackShape.Line(1)}) {
            assertTrue(shape.hits(new Vector2(2, 0), 2, aim, RANGE, 0));
            assertFalse(shape.hits(new Vector2(2, 0), 2.5f, aim, RANGE, 0));
            assertTrue(shape.hits(new Vector2(2, 0), 2.5f, aim, RANGE, 0.4f), "its side is nearer");
            assertFalse(shape.hits(new Vector2(0, 0), RANGE + 0.1f, aim, RANGE, 0.35f), "right above");
        }
    }

    @Test
    void lineOutlineMatchesWhatItHits() {
        assertOutlineMatchesHits(new AttackShape.Line(1), new Vector2(1, 0));
        assertOutlineMatchesHits(new AttackShape.Line(0.8f), new Vector2(0.6f, 0.8f));
    }
}
