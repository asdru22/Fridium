package io.github.asdru22.fridium.systems.physics;

import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.components.combat.ProjectileComponent;
import io.github.asdru22.fridium.components.physics.GravityComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.Collision;

/**
 * Applies gravity and moves entities by their velocity through the {@link Level} with {@link Collision}: walls stop them, low steps are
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
		world.each(GravityComponent.class, VelocityComponent.class, (g, vel) -> vel.v.z -= g.accel() * delta);
		world.eachEntity(TransformComponent.class, VelocityComponent.class, (e, t, vel) -> {
			if (e.hasComponent(ProjectileComponent.class)) t.pos.mulAdd(vel.v, delta);
			else Collision.move(level, t.pos, vel.v, delta, e.hasComponent(GravityComponent.class));
		});
	}
}
