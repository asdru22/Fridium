package io.github.asdru22.fridium.systems;

import io.github.asdru22.fridium.components.Gravity;
import io.github.asdru22.fridium.components.Transform;
import io.github.asdru22.fridium.components.Velocity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

/** Applies gravity, moves entities by their velocity and keeps entities with gravity on the flat floor. */
public final class PhysicsSystem implements GameSystem {
	/** Height an actor stands at: the floor tiles are at h = 0, so their top is at h = 1. */
	public static final float FLOOR_H = 1;

	public static boolean onFloor(Transform t) {
		return t.pos.z <= FLOOR_H;
	}

	@Override
	public void update(World world, float delta) {
		world.each(Gravity.class, Velocity.class, (g, vel) -> vel.v.z -= g.accel() * delta);
		world.each(Transform.class, Velocity.class, (t, vel) -> t.pos.mulAdd(vel.v, delta));
		world.each(Gravity.class, Transform.class, Velocity.class, (g, t, vel) -> {
			if (onFloor(t)) {
				t.pos.z = FLOOR_H;
				vel.v.z = Math.max(vel.v.z, 0);
			}
		});
	}
}
