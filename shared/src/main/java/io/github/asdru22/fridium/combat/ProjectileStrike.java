package io.github.asdru22.fridium.combat;

import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

/**
 * Told whom a projectile hits, and may change what that does, by one that carries it
 * ({@link io.github.asdru22.fridium.components.combat.ProjectileComponent#strikes}). Server side.
 */
public interface ProjectileStrike {
    /**
     * {@code hit}, which the projectile is about to deal to {@code target}, as it goes on: changed, or as it is. Called
     * while the world is being iterated too.
     */
    default Hit striking(World world, Entity target, Hit hit) {
        return hit;
    }

    /**
     * {@code target} took the projectile's hit, directly or by its splash; never one that dodged or blocked it. Called as
     * hits land, while the world is being iterated, so it may not spawn anything.
     */
    void struck(Entity target);
}
