package io.github.asdru22.fridium.systems;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import io.github.asdru22.fridium.components.Jump;
import io.github.asdru22.fridium.components.Transform;
import io.github.asdru22.fridium.components.Velocity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

/** Starts a jump on SPACE, only when the entity stands on the floor. */
public final class JumpInputSystem implements GameSystem {
	@Override
	public void update(World world, float delta) {
		if (!Gdx.input.isKeyJustPressed(Keys.SPACE)) return;
		world.each(Jump.class, Transform.class, Velocity.class, (jump, t, vel) -> {
			if (PhysicsSystem.onFloor(t)) vel.v.z = jump.speed();
		});
	}
}
