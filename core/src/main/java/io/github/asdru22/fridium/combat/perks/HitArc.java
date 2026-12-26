package io.github.asdru22.fridium.combat.perks;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;

/**
 * Tells which side a hit comes from, for perks that only cover one.
 */
final class HitArc {
    private HitArc() {
    }

    /**
     * Whether a hit pushing along {@code away} comes from within {@code arc} degrees in all around {@code dir}, both on
     * the f and g axes. One that pushes nowhere, such as one from thorns, comes from no side.
     */
    static boolean covers(Vector2 dir, double arc, Vector2 away) {
        if (away.isZero()) return false;
        if (arc >= 360) return true;
        // The hit comes from the side opposite to where it pushes.
        double cos = -dir.dot(away) / (dir.len() * away.len());
        return Math.acos(Math.clamp(cos, -1, 1)) * MathUtils.radiansToDegrees <= arc / 2;
    }
}
