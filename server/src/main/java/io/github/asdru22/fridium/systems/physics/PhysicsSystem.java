package io.github.asdru22.fridium.systems.physics;

import io.github.asdru22.fridium.combat.Pace;
import io.github.asdru22.fridium.components.combat.ProjectileComponent;
import io.github.asdru22.fridium.components.physics.GravityComponent;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.StopsOnLandingComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.Collision;
import io.github.asdru22.fridium.physics.Movement;

/**
 * Applies gravity and moves entities by their velocity through the {@link Level} with {@link Movement#integrate}: walls stop them, low steps are
 * climbed, and entities with gravity fall onto the ground while the rest stick to it. Projectiles fly freely; the
 * projectile system lands them.
 */
public final class PhysicsSystem implements GameSystem {
    private final Level level;

    public PhysicsSystem(Level level) {
        this.level = level;
    }

    @Override
    public void update(World world, float delta) {
        world.eachEntity(TransformComponent.class, VelocityComponent.class, (e, t, vel) -> {
            var gravity = e.getComponent(GravityComponent.class);
            float accel = gravity.map(GravityComponent::accel).orElse(0f);
            if (e.hasComponent(ProjectileComponent.class)) {
                // A slowed one flies the same way in more time, so its velocity stays what it was.
                float passed = Pace.delta(e, delta);
                vel.v.z -= accel * passed;
                t.pos.mulAdd(vel.v, passed);
            } else {
                var body = HitboxComponent.of(e);
                Movement.integrate(level, body, t.pos, vel.v, delta, accel, gravity.isPresent());
                if (e.hasComponent(StopsOnLandingComponent.class) && vel.v.z <= 0
                    && t.pos.z <= Collision.ground(level, body, t.pos.x, t.pos.y, t.pos.z)) {
                    vel.v.x = 0;
                    vel.v.y = 0;
                }
            }
        });
    }
}
