package io.github.asdru22.fridium.systems.ability;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.content.level.Level;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * How an Electric Field is drawn between three shots; a wire between two is {@link WirePathTest}'s.
 */
class WireShapeTest {
    private static final float FAR = 20;
    private static final String[] OPEN = {
        "P.........", "..........", "..........", "..........", "..........", "..........", "..........", ".........."};

    private static Optional<WireShape> field(String[] rows, float longest, float... ends) {
        var stopped = new Vector3[ends.length / 2];
        // Where an arrow stops in a foe, above the ground.
        for (int i = 0; i < stopped.length; i++) stopped[i] = new Vector3(ends[2 * i], ends[2 * i + 1], Level.FLOOR_H + 0.7f);
        return WireShape.of(Level.parse(rows), stopped, longest);
    }

    private static Vector3 floor(float f, float g) {
        return new Vector3(f, g, Level.FLOOR_H);
    }

    @Test
    void threeShotsCloseATriangleOnTheGround() {
        var shape = field(OPEN, FAR, 1, 1, 7, 1, 4, 6).orElseThrow();
        assertTrue(shape.closed());
        assertEquals(List.of(floor(1, 1), floor(7, 1), floor(4, 6)), shape.corners());
    }

    @Test
    void oneTooLargeIsDrawnInTowardItsMiddle() {
        var shape = field(OPEN, 3, 1, 1, 7, 1, 4, 4).orElseThrow();
        assertTrue(shape.closed());
        var corners = shape.corners();
        assertEquals(3, corners.get(0).dst(corners.get(1)), 1e-4f);
        assertEquals(4, (corners.get(0).x + corners.get(1).x + corners.get(2).x) / 3, 1e-4f);
        assertEquals(2, (corners.get(0).y + corners.get(1).y + corners.get(2).y) / 3, 1e-4f);
    }

    /**
     * A wall across one side only, whichever of the three it is.
     */
    @Test
    void aBlockedSideLeavesTheOtherTwoAsAWire() {
        var rows = OPEN.clone();
        // The first row has the highest g, so this is g = 1.
        rows[6] = "....#.....";
        float[][] orders = {{1, 1, 7, 1, 4, 6}, {4, 6, 1, 1, 7, 1}, {7, 1, 4, 6, 1, 1}};
        for (var ends : orders) {
            var shape = field(rows, FAR, ends).orElseThrow();
            assertFalse(shape.closed());
            assertEquals(3, shape.corners().size());
            assertEquals(floor(4, 6), shape.corners().get(1), "the free sides meet there");
        }
    }

    @Test
    void twoBlockedSidesLeaveOne() {
        var rows = OPEN.clone();
        for (int g = 3; g < 5; g++) rows[g] = "##########";
        var shape = field(rows, FAR, 1, 1, 7, 1, 4, 6).orElseThrow();
        assertFalse(shape.closed());
        assertEquals(List.of(floor(1, 1), floor(7, 1)), shape.corners());
    }

    @Test
    void threeShotsInOneSpotMakeNone() {
        assertTrue(field(OPEN, FAR, 3, 3, 3, 3, 3, 3).isEmpty());
    }
}
