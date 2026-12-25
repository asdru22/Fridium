package io.github.asdru22.fridium.systems.animation;

import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.components.animation.SquishComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.content.heroes.HeroDef;
import io.github.asdru22.fridium.entities.Hero;
import io.github.asdru22.fridium.physics.Collision;
import io.github.asdru22.fridium.physics.Movement;
import com.badlogic.gdx.math.Vector3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SquishSystemTest {
	private static final Level LEVEL = Level.parse(
			"#######",
			"#P.1..#",
			"#######");
	private static final float DT = 1 / 60f;

	private final World world = new World().addSystem(new SquishSystem(LEVEL));
	private final SquishComponent squish = new SquishComponent();
	private final VelocityComponent velocity = new VelocityComponent();

	SquishSystemTest() {
		world.spawn().addComponent(TransformComponent.class, new TransformComponent(0, 0, 0))
				.addComponent(SquishComponent.class, squish)
				.addComponent(VelocityComponent.class, velocity);
	}

	/** Puts the actor over tile (f, 1) at height h for one frame. */
	private void frame(float f, float h) {
		world.each(TransformComponent.class, t -> t.pos.set(f, 1, h));
		world.update(DT);
	}

	private float floor(float f) {
		return Collision.highestGround(LEVEL, f, 1);
	}

	@Test
	void squishesAfterFallingOneBlock() {
		frame(3, floor(3));
		frame(5, floor(3) - 0.5f);
		frame(5, floor(5));
		assertTrue(squish.left > 0);
	}

	@Test
	void noSquishAfterJumpOnFlatGround() {
		var p = new Vector3(5, 1, floor(5));
		var vel = new Vector3();
		var params = new Movement.Params(0, HeroDef.JUMP_STRENGTH, Hero.GRAVITY);
		frame(5, p.z);
		for (int i = 0; i < 60; i++) {
			Movement.step(LEVEL, p, vel, 0, 0, i == 0, null, DT, params);
			frame(5, p.z);
			assertFalse(squish.left > 0);
		}
	}

	@Test
	void tellsAJumpOnceAndNoLandingOnFlatGround() {
		var p = new Vector3(5, 1, floor(5));
		var params = new Movement.Params(0, HeroDef.JUMP_STRENGTH, Hero.GRAVITY);
		int jumps = 0;
		for (int i = 0; i < 60; i++) {
			Movement.step(LEVEL, p, velocity.v, 0, 0, i == 0, null, DT, params);
			frame(5, p.z);
			if (squish.jumped) jumps++;
			assertFalse(squish.landed);
		}
		assertEquals(1, jumps);
	}

	/** Walking off an edge, or up a step between two snapshots, is no jump. */
	@Test
	void leavingTheGroundWithoutRisingIsNoJump() {
		frame(3, floor(3));
		frame(5, floor(3) - 0.5f);
		assertFalse(squish.jumped);
		frame(5, floor(5));
		assertTrue(squish.landed);
		frame(5, floor(5));
		assertFalse(squish.landed);
		frame(5, floor(5) + 0.2f);
		assertFalse(squish.jumped);
	}
}
