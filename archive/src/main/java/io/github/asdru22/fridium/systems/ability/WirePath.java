package io.github.asdru22.fridium.systems.ability;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.physics.Collision;
import io.github.asdru22.fridium.physics.Ground;

import java.util.Optional;

/**
 * Where a wire strung from one point to another really runs: between two points on the ground, with nothing in its way.
 */
record WirePath(Vector3 from, Vector3 to) {
    /**
     * Tiles between the points looked at along the way.
     */
    static final float STEP = 0.1f;

    /**
     * The wire from the ground below {@code first} to the ground below {@code second}: only as far as it is
     * {@code longest} tiles long, or as a wall or a block higher than a step over it is in its way. A {@code first}
     * nobody could stand on, as on top of a wall, over a hole or outside the map, moves toward {@code second} until one
     * can. Empty if nothing is left.
     */
    static Optional<WirePath> of(Level level, Vector3 first, Vector3 second, float longest) {
        Vector3 a = below(level, first), b = below(level, second), from = null, to = null;
        int steps = Math.max(1, (int) Math.ceil(a.dst(b) / STEP));
        for (int i = 0; i <= steps; i++) {
            var next = new Vector3(a).lerp(b, (float) i / steps);
            if (!clear(level, next, next)) {
                if (from == null) continue;
                break;
            }
            if (from == null) from = next;
            to = next;
            if (from.dst(to) < longest) continue;
            to = new Vector3(to).sub(from).setLength(longest).add(from);
            break;
        }
        return from == null || from.dst(to) < STEP ? Optional.empty() : Optional.of(new WirePath(from, to));
    }

    /**
     * Whether nothing in {@code level} stands between {@code a} and {@code b}, both on the ground: no wall, and no block
     * rising more than a step ({@link Collision#STEP_UP}) above the straight line between them.
     */
    static boolean clear(Level level, Vector3 a, Vector3 b) {
        int steps = Math.max(1, (int) Math.ceil(a.dst(b) / STEP));
        for (int i = 0; i <= steps; i++) {
            var at = new Vector3(a).lerp(b, (float) i / steps);
            int tf = Ground.tile(at.x), tg = Ground.tile(at.y);
            float h = at.z + Collision.STEP_UP + Collision.EPSILON;
            // A ceiling at or under the height means the point is inside a block.
            if (level.closed(tf, tg) || level.ceiling(tf, tg, at.x, at.y, 0, h) <= h) return false;
        }
        return true;
    }

    /**
     * The ground below {@code at}; {@code at} itself where there is none.
     */
    static Vector3 below(Level level, Vector3 at) {
        float floor = level.floor(Ground.tile(at.x), Ground.tile(at.y), at.z + Collision.EPSILON);
        return new Vector3(at.x, at.y, Float.isNaN(floor) ? at.z : floor);
    }
}
