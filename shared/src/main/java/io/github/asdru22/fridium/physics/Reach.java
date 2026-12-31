package io.github.asdru22.fridium.physics;

import com.badlogic.gdx.math.Vector3;

/**
 * Whether one point is close enough to another to act on it, such as a hero opening a chest or taking an item, and
 * whether anything is between them. What strikes a body is measured by its {@link Hitbox}.
 */
public final class Reach {
    /**
     * Tiles between the points {@link #clear} checks along a line.
     */
    private static final float STEP = 0.1f;

    private Reach() {
    }

    /**
     * Whether {@code b} is at most {@code tiles} from {@code a}, up and down as along the floor.
     */
    public static boolean within(Vector3 a, Vector3 b, float tiles) {
        return a.dst2(b) <= tiles * tiles;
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
