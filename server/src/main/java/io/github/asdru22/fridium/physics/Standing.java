package io.github.asdru22.fridium.physics;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;

/**
 * Where something that comes from above, such as a totem or a keg, comes to stand.
 */
public final class Standing {
    /**
     * Tiles between the places looked at.
     */
    private static final float STEP = 0.1f;

    private Standing() {
    }

    /**
     * The highest ground at ({@code f}, {@code g}).
     */
    public static Vector3 ground(Ground level, float f, float g) {
        return new Vector3(f, g, Collision.highestGround(level, Hitbox.ACTOR, f, g));
    }

    /**
     * The ground at {@code at}, or at the nearest place from there straight toward {@code toward} where a body has room:
     * not inside a wall, nor outside the map. Null if there is none.
     */
    public static Vector3 nearest(Ground level, Vector2 at, Vector2 toward) {
        int steps = Math.max(1, (int) Math.ceil(at.dst(toward) / STEP));
        for (int i = 0; i <= steps; i++) {
            float share = (float) i / steps;
            var next = ground(level, at.x + (toward.x - at.x) * share, at.y + (toward.y - at.y) * share);
            if (Collision.fits(level, Hitbox.ACTOR, next.x, next.y, next.z, 0)) return next;
        }
        return null;
    }
}
