package io.github.asdru22.fridium.physics;

import com.badlogic.gdx.math.Vector3;

/**
 * Whether one point is close enough to another to act on it, such as a hero opening a chest or taking an item: near on
 * the floor and on about the same floor, so not through a ceiling.
 */
public final class Reach {
    /**
     * Tiles between the points {@link #clear} checks along a line.
     */
    private static final float STEP = 0.1f;

    /**
     * Tiles above or below, more than any hero gets off the ground, with a second jump in the air too (2.7 at most):
     * what a blow reaches that is to be avoided by stepping aside, never by jumping.
     */
    public static final float OVER_JUMPS = 3;

    private Reach() {
    }

    /**
     * How close one must be to act on a thing: tiles on the floor and tiles above or below.
     */
    public record Range(float radius, float height) {
    }

    /**
     * Whether {@code b} is within {@code range} of {@code a}.
     */
    public static boolean within(Vector3 a, Vector3 b, Range range) {
        return within(a, b, range.radius(), range.height());
    }

    /**
     * Whether {@code b} is at most {@code radius} tiles from {@code a} on the f and g axes and at most {@code height}
     * tiles above or below it.
     */
    public static boolean within(Vector3 a, Vector3 b, float radius, float height) {
        float df = b.x - a.x, dg = b.y - a.y;
        return df * df + dg * dg <= radius * radius && Math.abs(b.z - a.z) <= height;
    }

    /**
     * How far one gets from {@code from} along the unit vector ({@code dirF}, {@code dirG}) before {@link #clear} says
     * something is in the way, in tiles and at most {@code length}.
     */
    public static float clearFor(Ground level, Vector3 from, float dirF, float dirG, float length) {
        float h = from.z + Collision.STEP_UP + Collision.EPSILON;
        for (float d = 0; d < length; d += STEP)
            if (blocked(level, from.x + dirF * d, from.y + dirG * d, h)) return Math.max(0, d - STEP);
        return length;
    }

    /**
     * Whether nothing in {@code level} stands between {@code a} and {@code b}, both at foot height: no wall, and no
     * block rising more than a step ({@link Collision#STEP_UP}) above the straight line between them, so nothing is
     * reached through a wall.
     */
    public static boolean clear(Ground level, Vector3 a, Vector3 b) {
        float df = b.x - a.x, dg = b.y - a.y, dh = b.z - a.z;
        int steps = Math.max(1, (int) Math.ceil(Math.sqrt(df * df + dg * dg + dh * dh) / STEP));
        for (int i = 0; i <= steps; i++) {
            float t = (float) i / steps;
            if (blocked(level, a.x + df * t, a.y + dg * t, a.z + dh * t + Collision.STEP_UP + Collision.EPSILON))
                return false;
        }
        return true;
    }

    /**
     * Whether the point (f, g) at height {@code h} is in a block, or on a tile nobody ever stands on.
     */
    private static boolean blocked(Ground level, float f, float g, float h) {
        int tf = Ground.tile(f), tg = Ground.tile(g);
        // A ceiling at or under the height means the point is inside a block.
        return level.closed(tf, tg) || level.ceiling(tf, tg, f, g, 0, h) <= h;
    }
}
