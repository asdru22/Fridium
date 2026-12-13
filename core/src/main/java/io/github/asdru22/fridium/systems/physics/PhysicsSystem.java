package io.github.asdru22.fridium.systems.physics;

import io.github.asdru22.fridium.components.physics.GravityComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

/** Applies gravity, moves entities by their velocity and keeps entities with gravity on the flat floor. */
public final class PhysicsSystem implements GameSystem {
	/** Height an actor stands at: the floor tiles are at h = 0, so their top is at h = 1. */
	public static final float FLOOR_H = 1;

	public static boolean onFloor(TransformComponent t) {
		return t.pos.z <= FLOOR_H;
	}

	@Override
	public void update(World world, float delta) {
		world.each(GravityComponent.class, VelocityComponent.class, (g, vel) -> vel.v.z -= g.accel() * delta);
		world.each(TransformComponent.class, VelocityComponent.class, (t, vel) -> t.pos.mulAdd(vel.v, delta));
		world.each(GravityComponent.class, TransformComponent.class, VelocityComponent.class, (g, t, vel) -> {
			if (onFloor(t)) {
				t.pos.z = FLOOR_H;
				vel.v.z = Math.max(vel.v.z, 0);
			}
		});
	}
}
