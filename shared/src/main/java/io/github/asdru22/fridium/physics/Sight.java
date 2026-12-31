package io.github.asdru22.fridium.physics;

import com.badlogic.gdx.math.Vector3;

/**
 * Whether a wall is between an attack and what it strikes. In the way is whatever stops an arrow
 * ({@link Ground#blockTopAt}), so what one can shoot past one can also strike past. Goes over the whole line, so ask it
 * last, only for what is in reach.
 */
public final class Sight {
    /**
     * Tiles between the points looked at along a line, and between the places {@link #clearFor} asks for.
     */
    private static final float STEP = 0.1f;

    private Sight() {
    }

    /**
     * Whether a straight line from {@code from} to the middle, the top or the feet of {@code body}, standing at
     * {@code feet}, meets no block. One of the three is enough: right below a ledge the line to the middle of someone on
     * it touches the very corner of the block, that to their top does not.
     */
    public static boolean clear(Ground level, Vector3 from, Vector3 feet, Hitbox body) {
        return clear(level, from, feet, body, false);
    }

    /**
     * {@link #clear(Ground, Vector3, Vector3, Hitbox)} for a body that is a block or stands among some, such as a vase:
     * each line ends where it enters the tile of {@code feet}, or the block would be in its own way.
     */
    public static boolean clearToTile(Ground level, Vector3 from, Vector3 feet, Hitbox body) {
        return clear(level, from, feet, body, true);
    }

    private static boolean clear(Ground level, Vector3 from, Vector3 feet, Hitbox body, boolean toTile) {
        // A hair inside the body, or the floor it stands on would be in the way.
        float bottom = feet.z + Collision.EPSILON, top = feet.z + body.height() - Collision.EPSILON;
        return clear(level, from, feet.x, feet.y, feet.z + body.height() / 2, toTile)
            || clear(level, from, feet.x, feet.y, top, toTile)
            || clear(level, from, feet.x, feet.y, bottom, toTile);
    }

    /**
     * Whether the one straight line from {@code from} to {@code to} meets no block, as for a shot, which flies nowhere
     * else.
     */
    public static boolean clear(Ground level, Vector3 from, Vector3 to) {
        return clear(level, from, to.x, to.y, to.z, false);
    }

    /**
     * Whether the line from {@code from} to (f, g) at height {@code h} is free. Where it starts is not asked: whoever
     * strikes is there.
     */
    private static boolean clear(Ground level, Vector3 from, float f, float g, float h, boolean toTile) {
        float df = f - from.x, dg = g - from.y, dh = h - from.z;
        int tf = Ground.tile(f), tg = Ground.tile(g);
        int steps = Math.max(1, (int) Math.ceil(Math.sqrt(df * df + dg * dg + dh * dh) / STEP));
        for (int i = 1; i <= steps; i++) {
            float t = (float) i / steps, nf = from.x + df * t, ng = from.y + dg * t;
            if (toTile && Ground.tile(nf) == tf && Ground.tile(ng) == tg) return true;
            if (!Float.isNaN(level.blockTopAt(nf, ng, from.z + dh * t))) return false;
        }
        return true;
    }

    /**
     * How far along the unit vector ({@code dirF}, {@code dirG}) from {@code from} someone of normal size on the ground is
     * in {@link #clear sight} of it, in tiles and at most {@code length}: up to the first place where they are not. Places
     * where nobody stands, such as inside a vase, do not count.
     *
     * @param feet height of the ground under {@code from}; what rises more than a step over it is no ground
     */
    public static float clearFor(Ground level, Vector3 from, float feet, float dirF, float dirG, float length) {
        float free = 0;
        var at = new Vector3();
        int steps = (int) Math.ceil(length / STEP);
        for (int i = 1; i <= steps; i++) {
            float d = Math.min(length, i * STEP), f = from.x + dirF * d, g = from.y + dirG * d;
            float floor = level.floorAt(f, g, feet + Collision.STEP_UP + Collision.EPSILON);
            if (Float.isNaN(floor)) continue;
            if (!clear(level, from, at.set(f, g, floor), Hitbox.ACTOR)) return free;
            free = d;
        }
        return free;
    }
}
