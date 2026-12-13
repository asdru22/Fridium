package io.github.asdru22.fridium.systems;

import io.github.asdru22.fridium.components.Animator;
import io.github.asdru22.fridium.components.Animator.Action;
import io.github.asdru22.fridium.components.Dying;
import io.github.asdru22.fridium.components.Velocity;
import io.github.asdru22.fridium.components.Visual;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

/**
 * Advances animations and picks walk or idle from horizontal movement. A one-shot action, such as an attack, plays
 * to its end first. {@link Dying} entities freeze.
 */
public final class AnimationSystem implements GameSystem {
	@Override
	public void update(World world, float delta) {
		world.eachEntity(Animator.class, Visual.class, (e, anim, visual) -> {
			if (e.hasComponent(Dying.class)) return; // dying entities hold their last frame
			anim.advance(delta);
			if (anim.oneShot() && !visual.clip(anim.action()).front().isAnimationFinished(anim.time())) return;

			boolean moving = e.getComponent(Velocity.class).map(v -> v.v.x != 0 || v.v.y != 0).orElse(false);
			anim.loop(moving ? Action.WALK : Action.IDLE);
		});
	}
}
