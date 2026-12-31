package io.github.asdru22.fridium.physics;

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
     * Where what comes down onto {@code at} lies ({@link Ground#landing}).
     */
    public static Vector3 ground(Ground level, Vector3 at) {
        return new Vector3(at.x, at.y, level.landing(at.x, at.y, at.z));
    }

    /**
     * The {@link #ground} of {@code at}, or of the nearest place from there straight toward {@code toward} where a body has
     * room: not inside a wall, nor outside the map. Null if there is none.
     */
    public static Vector3 nearest(Ground level, Vector3 at, Vector3 toward) {
        int steps = Math.max(1, (int) Math.ceil(at.dst(toward) / STEP));
        for (int i = 0; i <= steps; i++) {
            float share = (float) i / steps;
            var next = ground(level, new Vector3(at).lerp(toward, share));
            if (Collision.fits(level, Hitbox.ACTOR, next.x, next.y, next.z, 0)) return next;
        }
        return null;
    }
}
