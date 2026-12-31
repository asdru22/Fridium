package io.github.asdru22.fridium.systems.animation;

import io.github.asdru22.fridium.components.animation.SquishComponent;
import io.github.asdru22.fridium.components.net.PredictionComponent;
import io.github.asdru22.fridium.components.physics.GravityComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.content.heroes.HeroDef;
import io.github.asdru22.fridium.physics.AirJumps;
import io.github.asdru22.fridium.physics.Collision;
import io.github.asdru22.fridium.physics.Hitbox;
import io.github.asdru22.fridium.physics.Movement;
import com.badlogic.gdx.math.Vector3;
import org.junit.jupiter.api.Test;

import java.util.function.IntConsumer;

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
		return Collision.ground(LEVEL, Hitbox.ACTOR, f, 1, Float.POSITIVE_INFINITY);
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
		var params = new Movement.Params(0, HeroDef.JUMP_STRENGTH, 0, GravityComponent.ACTOR, Hitbox.ACTOR);
		frame(5, p.z);
		for (int i = 0; i < 60; i++) {
			Movement.step(LEVEL, p, vel, 0, 0, i == 0, new AirJumps(), null, DT, params);
			frame(5, p.z);
			assertFalse(squish.left > 0);
		}
	}

	@Test
	void tellsAJumpOnceAndNoLandingOnFlatGround() {
		var p = new Vector3(5, 1, floor(5));
		var params = new Movement.Params(0, HeroDef.JUMP_STRENGTH, 0, GravityComponent.ACTOR, Hitbox.ACTOR);
		int jumps = 0;
		for (int i = 0; i < 60; i++) {
			Movement.step(LEVEL, p, velocity.v, 0, 0, i == 0, new AirJumps(), null, DT, params);
			frame(5, p.z);
			if (squish.jumped) jumps++;
			assertFalse(squish.landed);
		}
		assertEquals(1, jumps);
	}

	/** Frames in the air at these upward speeds and counts of jumps in the air; returns how many jumps were told. */
	private int told(float[] speeds, int[] used, IntConsumer count) {
		int jumps = 0;
		for (int i = 0; i < speeds.length; i++) {
			velocity.v.z = speeds[i];
			count.accept(used[i]);
			frame(5, floor(5) + 0.5f);
			if (squish.jumped) jumps++;
		}
		return jumps;
	}

	@Test
	void aSpeedThatJittersInTheAirIsNoJump() {
		frame(5, floor(5));
		assertEquals(1, told(new float[]{9, 8.2f, 8.6f, 7, 7.9f, 5, 6.5f, 3, 4.4f, 1, 2.5f, -1, 1.5f, -3, 2}, new int[15],
				n -> squish.airJumps = n), "the one from the ground");
	}

	/** The speed between two snapshots grows over several frames, as it is drawn: still one jump. */
	@Test
	void tellsAJumpInTheAirOnce() {
		frame(5, floor(5));
		assertEquals(1, told(new float[]{9, 6, 3, -2}, new int[4], n -> squish.airJumps = n));
		assertEquals(1, told(new float[]{-1, 3, 7, 8, 5, 6}, new int[]{1, 1, 1, 1, 1, 1}, n -> squish.airJumps = n));
		frame(5, floor(5));
		squish.airJumps = 0;
		frame(5, floor(5));
		assertEquals(2, told(new float[]{9, 6, 8, 7}, new int[]{0, 0, 1, 1}, n -> squish.airJumps = n), "after landing");
	}

	/** Of the own hero the prediction counts, not the snapshot; a rewind may lose the jump and make it again. */
	@Test
	void aRewoundJumpIsToldOnce() {
		var p = new PredictionComponent();
		world.eachEntity(SquishComponent.class, (e, s) -> e.addComponent(PredictionComponent.class, p));
		frame(5, floor(5));
		squish.airJumps = 3;
		assertEquals(2, told(new float[]{9, 6, 8.5f, 5.5f, 8.2f, 7.9f, 8, 7}, new int[]{0, 0, 1, 0, 1, 1, 0, 1},
				n -> p.air.used = n));
	}

	/** Landing and jumping at once: the count of the last flight lasts until the next jump. */
	@Test
	void anotherFlightTellsItsOwn() {
		frame(5, floor(5));
		assertEquals(2, told(new float[]{9, 8}, new int[]{0, 1}, n -> squish.airJumps = n));
		frame(5, floor(5));
		assertEquals(2, told(new float[]{9, 8}, new int[]{0, 1}, n -> squish.airJumps = n));
	}

	@Test
	void oneThatComesIntoViewInTheAirIsNotHeardJumping() {
		assertEquals(0, told(new float[]{-1, -2}, new int[]{1, 1}, n -> squish.airJumps = n));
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
