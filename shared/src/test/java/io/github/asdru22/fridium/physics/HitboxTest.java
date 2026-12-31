package io.github.asdru22.fridium.physics;

import com.badlogic.gdx.math.Vector3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HitboxTest {
    /**
     * Two tiles wide and three tall, standing at (5, 5, 1): it ends at height 4.
     */
    private static final Hitbox BODY = new Hitbox(1, 3);
    private static final Vector3 FEET = new Vector3(5, 5, 1);

    private static void assertGap(float floor, float up, float f, float g, float h) {
        var gap = BODY.gap(new Vector3(f, g, h), FEET);
        assertEquals(floor, gap.floor(), 1e-5, "along the floor");
        assertEquals(up, gap.up(), 1e-5, "up or down");
    }

    private static float entered(float f0, float g0, float h0, float f1, float g1, float h1) {
        return BODY.entered(new Vector3(f0, g0, h0), new Vector3(f1, g1, h1), FEET);
    }

    @Test
    void theGapIsToItsNearestPoint() {
        assertGap(0, 0, 5.5f, 5, 2);
        assertGap(2, 0, 8, 5, 2);
        assertGap(0, 1.5f, 5.5f, 5, 5.5f);
        assertGap(0, 0.5f, 5, 5, 0.5f);
        assertGap(3, 4, 5, 9, 8);
        assertEquals(5, BODY.gap(new Vector3(5, 9, 8), FEET).length(), 1e-5, "past its top edge");
    }

    @Test
    void itsMiddleIsHalfwayUp() {
        assertEquals(new Vector3(5, 5, 2.5f), BODY.middle(FEET));
        assertEquals(new Hitbox(2, 6), BODY.scaled(2));
    }

    @Test
    void aLineAcrossEntersAtItsSide() {
        assertEquals(0.4f, entered(0, 5, 2, 10, 5, 2), 1e-5);
        assertEquals(0.4f, entered(10, 5, 2, 0, 5, 2), 1e-5);
        assertTrue(Float.isNaN(entered(0, 6.1f, 2, 10, 6.1f, 2)), "past its side");
        assertTrue(Float.isNaN(entered(0, 5, 2, 3.9f, 5, 2)), "short of it");
        assertTrue(Float.isNaN(entered(6.1f, 5, 2, 10, 5, 2)), "away from it");
    }

    @Test
    void aLineStraightDownEntersAtItsTop() {
        assertEquals(0.6f, entered(5.5f, 5, 10, 5.5f, 5, 0), 1e-5);
        assertTrue(Float.isNaN(entered(6.1f, 5, 10, 6.1f, 5, 0)), "beside it");
        assertTrue(Float.isNaN(entered(5, 5, 10, 5, 5, 4.1f)), "it ends above");
    }

    @Test
    void aLineThatStartsInsideEntersAtOnce() {
        assertEquals(0, entered(5, 5, 2, 10, 5, 2));
        assertEquals(0, entered(5, 5, 2, 5, 5, 2), "it need not go anywhere");
        assertTrue(Float.isNaN(entered(5, 5, 6, 5, 5, 6)));
    }

    @Test
    void aLineOverOrUnderItMisses() {
        assertTrue(Float.isNaN(entered(0, 5, 4.1f, 10, 5, 4.1f)));
        assertTrue(Float.isNaN(entered(0, 5, 0.9f, 10, 5, 0.9f)));
        // Low enough only once it is past.
        assertTrue(Float.isNaN(entered(0, 5, 8, 10, 5, 3)));
        assertEquals(0.5f, entered(0, 5, 6, 10, 5, 2), 1e-5, "in through its top");
    }
}
