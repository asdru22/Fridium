package io.github.asdru22.fridium.systems.ability;

import com.badlogic.gdx.math.Vector3;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class WireTouchTest {
    private static final List<Vector3> WIRE = List.of(new Vector3(1, 1, 1), new Vector3(5, 4, 1));

    private static boolean touches(float f, float g, float h) {
        return WireTouch.touches(WIRE, new Vector3(f, g, h));
    }

    @Test
    void touchesAllAlongTheWireAndNotBesideIt() {
        for (int i = 0; i <= 10; i++) {
            float f = 1 + 0.4f * i, g = 1 + 0.3f * i;
            // Straight away from it, on both sides.
            for (int side : new int[]{-1, 1}) {
                assertTrue(touches(f - side * 0.6f * 0.3f, g + side * 0.8f * 0.3f, 1), "at " + i);
                assertFalse(touches(f - side * 0.6f * 0.4f, g + side * 0.8f * 0.4f, 1), "beside " + i);
            }
        }
    }

    @Test
    void endsWhereTheWireDoes() {
        assertTrue(touches(1 - 0.8f * 0.3f, 1 - 0.6f * 0.3f, 1));
        assertFalse(touches(1 - 0.8f * 0.4f, 1 - 0.6f * 0.4f, 1));
        assertFalse(touches(9, 7, 1), "on its line, but far past its end");
    }

    @Test
    void aHopDoesNotClearItButAnotherFloorDoes() {
        assertTrue(touches(3, 2.5f, 2.2f));
        assertFalse(touches(3, 2.5f, 3));
        assertFalse(touches(3, 2.5f, -1));
    }

    @Test
    void risesWithTheWire() {
        var up = List.of(new Vector3(0, 0, 1), new Vector3(4, 0, 5));
        assertTrue(WireTouch.touches(up, new Vector3(4, 0, 5)));
        assertFalse(WireTouch.touches(up, new Vector3(4, 0, 1)));
    }

    @Test
    void followsEveryCorner() {
        var bent = List.of(new Vector3(0, 0, 1), new Vector3(2, 0, 1), new Vector3(2, 2, 1));
        assertTrue(WireTouch.touches(bent, new Vector3(1, 0, 1)));
        assertTrue(WireTouch.touches(bent, new Vector3(2, 1, 1)));
        assertFalse(WireTouch.touches(bent, new Vector3(1, 1, 1)), "nothing between its first corner and its last");
    }

    @Test
    void oneWithoutLengthIsASpot() {
        var spot = List.of(new Vector3(1, 1, 1), new Vector3(1, 1, 1));
        assertTrue(WireTouch.touches(spot, new Vector3(1.2f, 1, 1)));
        assertFalse(WireTouch.touches(spot, new Vector3(2, 1, 1)));
    }
}
