package io.github.asdru22.fridium.physics;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.Level;

/**
 * Whether one point is close enough to another to act on it, such as a hero opening a chest or taking an item: near on
 * the floor and on about the same floor, so not through a ceiling.
 */
public final class Reach {
    /**
     * Tiles between the points {@link #clear} checks along a line.
     */
    private static final float STEP = 0.1f;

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
     * Whether nothing in {@code level} stands between {@code a} and {@code b}, both at foot height: no wall, and no
     * block rising more than a step ({@link Collision#STEP_UP}) above the straight line between them, so nothing is
     * reached through a wall.
     */
    public static boolean clear(Level level, Vector3 a, Vector3 b) {
        float df = b.x - a.x, dg = b.y - a.y, dh = b.z - a.z;
        int steps = Math.max(1, (int) Math.ceil(Math.sqrt(df * df + dg * dg) / STEP));
        for (int i = 0; i <= steps; i++) {
            float t = (float) i / steps;
            int tf = Level.tile(a.x + df * t), tg = Level.tile(a.y + dg * t);
            float h = a.z + dh * t + Collision.STEP_UP + Collision.EPSILON;
            // A ceiling at or under the height means the point is inside a block.
            if (level.solid(tf, tg) || level.ceiling(tf, tg, h) <= h) return false;
        }
        return true;
    }
}
