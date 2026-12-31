package io.github.asdru22.fridium.physics;

import com.badlogic.gdx.math.Vector3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ReachTest {
    @Test
    void withinIsOneDistanceInAllDirections() {
        var a = new Vector3(0, 0, 0);
        assertTrue(Reach.within(a, new Vector3(3, 4, 0), 5));
        assertFalse(Reach.within(a, new Vector3(3, 4.1f, 0), 5));
        assertTrue(Reach.within(a, new Vector3(0, 0, -5), 5));
        assertFalse(Reach.within(a, new Vector3(0, 0, 5.1f), 5));
        assertFalse(Reach.within(a, new Vector3(3, 4, 1), 5), "as far as it goes on the floor, and up too");
    }
}
