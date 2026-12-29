package io.github.asdru22.fridium.systems.render.world;

import com.badlogic.gdx.math.Vector2;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GuardWallShapeTest {
    /**
     * Each column as x, lowest and highest pixel.
     */
    private static List<int[]> columns(float f, float g, float arc, boolean near) {
        var out = new ArrayList<int[]>();
        new GuardWallShape(new Vector2(f, g), arc, near).each((x, low, high) -> out.add(new int[]{x, low, high}));
        return out;
    }

    @Test
    void aGuardTowardTheCameraStandsOnlyInFront() {
        var near = columns(-1, -1, 120, true);
        assertTrue(columns(-1, -1, 120, false).isEmpty());
        assertTrue(near.stream().allMatch(c -> c[2] <= 0));
        for (int i = 1; i < near.size(); i++) assertEquals(near.get(i - 1)[0] + 1, near.get(i)[0], "no gaps");
    }

    @Test
    void aGuardAwayFromTheCameraStandsOnlyBehind() {
        assertTrue(columns(1, 1, 120, true).isEmpty());
        assertTrue(columns(1, 1, 120, false).stream().allMatch(c -> c[1] >= 0));
    }

    @Test
    void aGuardToTheRightIsSplitAroundItsHolder() {
        for (boolean near : new boolean[]{true, false}) {
            var half = columns(1, -1, 120, near);
            assertTrue(!half.isEmpty() && half.stream().allMatch(c -> c[0] > 0));
        }
    }

    @Test
    void aGuardAllAroundReachesBothSides() {
        var near = columns(0, -1, 360, true);
        assertTrue(near.getFirst()[0] < -7 && near.getLast()[0] > 7);
    }
}
