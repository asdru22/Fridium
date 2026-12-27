package io.github.asdru22.fridium.combat.perks;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.ecs.Entity;

/**
 * Tells which side a hit comes from, for perks that only cover one.
 */
final class HitArc {
    /**
     * Degrees of the front of a mob that covers the half circle it faces.
     */
    private static final double FRONT = 180;

    private HitArc() {
    }

    /**
     * Whether a hit on {@code self} pushing along {@code away} comes from the half circle it faces. One that pushes
     * nowhere, and one on an entity that faces nowhere, does not.
     */
    static boolean fromFront(Entity self, Vector2 away) {
        return self.getComponent(FacingComponent.class).map(f -> f.direction)
            .map(d -> covers(new Vector2(d.worldF, d.worldG), FRONT, away)).orElse(false);
    }

    /**
     * Whether a hit on {@code self} pushing along {@code away} comes from the half circle behind it. One that pushes
     * nowhere, and one on an entity that faces nowhere, does not.
     */
    static boolean fromBehind(Entity self, Vector2 away) {
        return !away.isZero() && self.hasComponent(FacingComponent.class) && !fromFront(self, away);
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
