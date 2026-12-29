package io.github.asdru22.fridium.physics;

import com.badlogic.gdx.math.Vector3;
import org.junit.jupiter.api.Test;
import io.github.asdru22.fridium.content.level.Level;

import static org.junit.jupiter.api.Assertions.*;

class ReachTest {
    /**
     * Along f from (1, g) to (3, g): what stands at f = 2 differs per row.
     */
    private static final Level LEVEL = Level.parse(
        "#####",
        "#.#.#",
        "#.1.#",
        "#.a.#",
        "#P..#",
        "#####");

    private static boolean clearAlong(int g) {
        return Reach.clear(LEVEL, new Vector3(1, g, Level.FLOOR_H), new Vector3(3, g, Level.FLOOR_H));
    }

    @Test
    void reachesAcrossFloorAndHalfStepsButNotThroughBlocksOrWalls() {
        assertTrue(clearAlong(1), "floor");
        assertTrue(clearAlong(2), "half step");
        assertFalse(clearAlong(3), "full block");
        assertFalse(clearAlong(4), "wall");
    }

    @Test
    void withinIsBoundedOnTheFloorAndInHeight() {
        var a = new Vector3(0, 0, 0);
        var range = new Reach.Range(5, 1);
        assertTrue(Reach.within(a, new Vector3(3, 4, 1), range));
        assertFalse(Reach.within(a, new Vector3(3, 4.1f, 0), range));
        assertFalse(Reach.within(a, new Vector3(0, 0, 1.1f), range));
    }
}
