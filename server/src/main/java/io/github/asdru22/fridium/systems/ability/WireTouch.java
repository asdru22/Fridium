package io.github.asdru22.fridium.systems.ability;

import com.badlogic.gdx.math.Vector3;

import java.util.List;

/**
 * Whether someone touches a wire, or is inside a field of them: plain geometry, apart from {@link WireSystem} so it is tested alone.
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
     * Whether someone with its feet at {@code feet} touches the wire that runs through {@code corners} on the ground. A
     * {@code closed} one runs back to its first corner too, and whoever is inside the triangle touches it as well.
     */
    static boolean touches(List<Vector3> corners, boolean closed, Vector3 feet) {
        for (int i = 1; i < corners.size(); i++) if (touches(corners.get(i - 1), corners.get(i), feet)) return true;
        return closed && (touches(corners.getLast(), corners.getFirst(), feet)
            || inside(corners.get(0), corners.get(1), corners.get(2), feet));
    }

    /**
     * Whether something that flies straight from {@code from} to {@code to} goes over the wire through {@code corners},
     * no higher above it than {@link #HEIGHT}. Over a {@code closed} one, ending inside the triangle counts too.
     */
    static boolean crosses(List<Vector3> corners, boolean closed, Vector3 from, Vector3 to) {
        for (int i = 1; i < corners.size(); i++) if (crosses(corners.get(i - 1), corners.get(i), from, to)) return true;
        return closed && (crosses(corners.getLast(), corners.getFirst(), from, to)
            || inside(corners.get(0), corners.get(1), corners.get(2), to));
    }

    private static boolean crosses(Vector3 a, Vector3 b, Vector3 from, Vector3 to) {
        float df = b.x - a.x, dg = b.y - a.y, wf = to.x - from.x, wg = to.y - from.y;
        float across = df * wg - dg * wf;
        // Side by side, or straight down: it never gets from one side to the other.
        if (across == 0) return false;
        // How far along each of the two they meet, from 0 to 1.
        float onWire = ((from.x - a.x) * wg - (from.y - a.y) * wf) / across;
        float onWay = ((from.x - a.x) * dg - (from.y - a.y) * df) / across;
        if (onWire < 0 || onWire > 1 || onWay < 0 || onWay > 1) return false;
        return Math.abs(from.z + (to.z - from.z) * onWay - a.z - (b.z - a.z) * onWire) <= HEIGHT;
    }

    /**
     * Whether {@code feet} are over or under the triangle between the three points, no farther than {@link #HEIGHT}.
     */
    private static boolean inside(Vector3 a, Vector3 b, Vector3 c, Vector3 feet) {
        float area = (b.x - a.x) * (c.y - a.y) - (b.y - a.y) * (c.x - a.x);
        // One without an inside: all three on a line.
        if (area == 0) return false;
        // How much of each corner is in the point: none is negative inside.
        float inB = ((feet.x - a.x) * (c.y - a.y) - (feet.y - a.y) * (c.x - a.x)) / area;
        float inC = ((b.x - a.x) * (feet.y - a.y) - (b.y - a.y) * (feet.x - a.x)) / area;
        float inA = 1 - inB - inC;
        return inA >= 0 && inB >= 0 && inC >= 0 && Math.abs(inA * a.z + inB * b.z + inC * c.z - feet.z) <= HEIGHT;
    }

    private static boolean touches(Vector3 a, Vector3 b, Vector3 feet) {
        float df = b.x - a.x, dg = b.y - a.y, length2 = df * df + dg * dg;
        // How far along, from 0 to 1, it comes closest on the floor.
        float share = length2 == 0 ? 0 : Math.clamp(((feet.x - a.x) * df + (feet.y - a.y) * dg) / length2, 0f, 1f);
        float f = a.x + df * share - feet.x, g = a.y + dg * share - feet.y, h = a.z + (b.z - a.z) * share - feet.z;
        return f * f + g * g <= RADIUS * RADIUS && Math.abs(h) <= HEIGHT;
    }
}
