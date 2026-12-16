package io.github.asdru22.fridium.systems.animation;

import io.github.asdru22.fridium.components.animation.AnimatorComponent;
import io.github.asdru22.fridium.components.animation.SquishComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.ecs.World;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AnimationSystemTest {
	@Test
	void holdsTheTakeoffFrameWhileAirborne() {
		var world = new World().addSystem(new AnimationSystem());
		var anim = new AnimatorComponent();
		var velocity = new VelocityComponent();
		var squish = new SquishComponent();
		world.spawn().addComponent(AnimatorComponent.class, anim)
				.addComponent(VelocityComponent.class, velocity)
				.addComponent(SquishComponent.class, squish);
		velocity.v.x = 1;
		world.update(0.1f);
		world.update(0.1f);
		float time = anim.time();

		squish.airborne = true;
		velocity.v.x = 0;
		world.update(0.1f);

		assertEquals(AnimatorComponent.Action.WALK, anim.action());
		assertEquals(time, anim.time());
	}
}
