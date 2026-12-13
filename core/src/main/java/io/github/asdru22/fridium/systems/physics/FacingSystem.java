package io.github.asdru22.fridium.systems.physics;

import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.components.render.AnimatorComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

/**
 * Turns entities toward their horizontal movement. Standing still keeps the last direction, and so does a one-shot
 * action such as an attack, so the attacker keeps facing where it struck while it walks.
 */
public final class FacingSystem implements GameSystem {
	private static final float EPSILON = 1e-3f;

	@Override
	public void update(World world, float delta) {
		world.eachEntity(VelocityComponent.class, FacingComponent.class, (e, vel, facing) -> {
			if (e.getComponent(AnimatorComponent.class).map(AnimatorComponent::oneShot).orElse(false)) return;
			// Same projection as Iso.toScreen, without the height: screen x follows f - g, screen y follows f + g.
			float screenX = clean(vel.v.x - vel.v.y);
			float screenY = clean(vel.v.x + vel.v.y);
			if (screenX != 0 || screenY != 0) facing.direction = facing.direction.toward(screenX, screenY);
		});
	}

	private static float clean(float v) {
		return Math.abs(v) < EPSILON ? 0 : v;
	}
}
