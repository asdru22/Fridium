package io.github.asdru22.fridium.systems.render;

import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.components.render.AnimatorComponent;
import io.github.asdru22.fridium.components.render.AnimatorComponent.Action;
import io.github.asdru22.fridium.components.render.VisualComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

/**
 * Advances animations and picks walk or idle from horizontal movement. A one-shot action, such as an attack, plays
 * to its end first. {@link DyingComponent} entities freeze.
 */
public final class AnimationSystem implements GameSystem {
	@Override
	public void update(World world, float delta) {
		world.eachEntity(AnimatorComponent.class, VisualComponent.class, (e, anim, visual) -> {
			if (e.hasComponent(DyingComponent.class)) return; // dying entities hold their last frame
			anim.advance(delta);
			if (anim.oneShot() && !visual.clip(anim.action()).front().isAnimationFinished(anim.time())) return;

			boolean moving = e.getComponent(VelocityComponent.class).map(v -> v.v.x != 0 || v.v.y != 0).orElse(false);
			anim.loop(moving ? Action.WALK : Action.IDLE);
		});
	}
}
