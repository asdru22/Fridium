package io.github.asdru22.fridium.systems.input;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import io.github.asdru22.fridium.components.physics.JumpComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;

/** Starts a jump on SPACE, only when the entity stands on the floor. */
public final class JumpInputSystem implements GameSystem {
	@Override
	public void update(World world, float delta) {
		if (!Gdx.input.isKeyJustPressed(Keys.SPACE)) return;
		world.each(JumpComponent.class, TransformComponent.class, VelocityComponent.class, (jumpComponent, t, vel) -> {
			if (PhysicsSystem.onFloor(t)) vel.v.z = jumpComponent.speed();
		});
	}
}
