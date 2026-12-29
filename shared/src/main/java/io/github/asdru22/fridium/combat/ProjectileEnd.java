package io.github.asdru22.fridium.combat;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.ecs.World;

/**
 * Told where a projectile's flight ended, by one that carries it
 * ({@link io.github.asdru22.fridium.components.combat.ProjectileComponent#ends}). Server side.
 */
public interface ProjectileEnd {
    /**
     * The projectile stopped {@code at}: it reached the ground or a wall, hit its last target, or ran out of range or
     * level, where {@code at} may be outside the grid. Called once per projectile, for its last stop alone: not for a
     * foe it flies through or jumps on from, nor for a bounce. Never for one taken away in flight, as with a shooter who
     * leaves. Called outside {@link World} iteration, so it may spawn entities.
     */
    void ended(World world, Vector3 at);
}
