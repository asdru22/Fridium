package io.github.asdru22.fridium.systems;

import io.github.asdru22.fridium.components.Health;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

/** Removes entities whose {@link Health} reached 0. */
public final class DeathSystem implements GameSystem {
	@Override
	public void update(World world, float delta) {
		world.eachEntity(Health.class, (e, h) -> {
			if (h.isDead()) world.despawn(e);
		});
	}
}
