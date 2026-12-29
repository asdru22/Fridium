package io.github.asdru22.fridium.systems.ability;

import com.badlogic.gdx.math.Vector3;

import java.util.List;

/**
 * Whether someone touches a wire: plain geometry, apart from {@link WireSystem} so it is tested alone.
 */
final class WireTouch {
    /**
     * Tiles from the wire at which someone still touches it: about half a body's width, as for arrows.
     */
    static final float RADIUS = 0.35f;
    /**
     * Tiles its feet may be over or under the wire: more than a mob hops, less than a floor above or below.
     */
    static final float HEIGHT = 1.5f;

    private WireTouch() {
    }

    /**
     * Whether someone with its feet at {@code feet} touches the wire that runs through {@code corners} on the ground.
     */
    static boolean touches(List<Vector3> corners, Vector3 feet) {
        for (int i = 1; i < corners.size(); i++) if (touches(corners.get(i - 1), corners.get(i), feet)) return true;
        return false;
    }

    private static boolean touches(Vector3 a, Vector3 b, Vector3 feet) {
        float df = b.x - a.x, dg = b.y - a.y, length2 = df * df + dg * dg;
        // How far along, from 0 to 1, it comes closest on the floor.
        float share = length2 == 0 ? 0 : Math.clamp(((feet.x - a.x) * df + (feet.y - a.y) * dg) / length2, 0f, 1f);
        float f = a.x + df * share - feet.x, g = a.y + dg * share - feet.y, h = a.z + (b.z - a.z) * share - feet.z;
        return f * f + g * g <= RADIUS * RADIUS && Math.abs(h) <= HEIGHT;
    }
}
