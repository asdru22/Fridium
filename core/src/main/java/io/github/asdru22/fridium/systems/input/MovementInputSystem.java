package io.github.asdru22.fridium.systems.input;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.components.control.WasdMovementComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

/**
 * Turns W, A, S, D into horizontal velocity. Keys are relative to the screen, so the direction is rotated 45 degrees
 * into the isometric f and g axes: up on screen is +f +g, right on screen is +f -g.
 */
public final class MovementInputSystem implements GameSystem {
	private final Vector2 dir = new Vector2();

	@Override
	public void update(World world, float delta) {
		float up = axis(Keys.W, Keys.S);
		float right = axis(Keys.D, Keys.A);
		dir.set(up + right, up - right).nor();

		world.each(WasdMovementComponent.class, VelocityComponent.class, (m, vel) -> {
			vel.v.x = dir.x * m.speed();
			vel.v.y = dir.y * m.speed();
		});
	}

	private static float axis(int positive, int negative) {
		return (Gdx.input.isKeyPressed(positive) ? 1 : 0) - (Gdx.input.isKeyPressed(negative) ? 1 : 0);
	}
}
