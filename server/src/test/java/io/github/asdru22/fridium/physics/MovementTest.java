package io.github.asdru22.fridium.physics;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.upgrades.HighGround;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.ability.DashComponent;
import io.github.asdru22.fridium.components.ability.SkillsComponent;
import io.github.asdru22.fridium.components.net.PlayerInputComponent;
import io.github.asdru22.fridium.components.physics.Movers;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.content.abilities.AbilityUpgrade;
import io.github.asdru22.fridium.content.blocks.BlockState;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.Marker;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.content.abilities.Abilities;
import io.github.asdru22.fridium.content.abilities.Ability;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.entities.EnemySpawner;
import io.github.asdru22.fridium.entities.Hero;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.content.skills.SkillTrees;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.systems.ability.DashSystem;
import io.github.asdru22.fridium.systems.ability.HookSystem;
import io.github.asdru22.fridium.systems.input.PlayerInputSystem;
import io.github.asdru22.fridium.systems.physics.HopSystem;
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;
import io.github.asdru22.fridium.server.start.Presets;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The server's systems and the client's prediction, both on {@link Movement}, must move a hero the same way. */
class MovementTest {
	/** A small room with a wall to bump into and a hill to walk up and jump off. */
	private static final Level LEVEL = Level.parse(
			"#########",
			"#.......#",
			"#..12...#",
			"#..12...#",
			"#P......#",
			"#########");

	private static final List<List<BlockState>> WOOD = List.of(
			Blocks.stack(Blocks.GRASS, Blocks.TRUNK, Blocks.LEAVES), Blocks.stack(Blocks.GRASS, Blocks.ROCK),
			Blocks.stack(Blocks.GRASS, Blocks.PILLAR, Blocks.BARRIER));

	private record Input(float moveF, float moveG, boolean jump) {
	}

	@Test
	void serverAndPredictionAgree() {
		// The script must actually climb, jump and land, or the test proves little.
		assertTrue(highestAgreed(LEVEL, script()) > Level.FLOOR_H + 1, "hero never got above the first step");
	}

	/** Among trees, rocks and pillars, whose shapes are not whole tiles, wherever the hero walks and jumps. */
	@Test
	void serverAndPredictionAgreeInAWood() {
		var rng = new SplittableRandom(1);
		float highest = 0;
		for (int walk = 0; walk < 20; walk++) {
			var b = Level.builder(9, 9);
			for (int f = 0; f < 9; f++) for (int g = 0; g < 9; g++) b.column(f, g, Blocks.stack(Blocks.GRASS));
			for (int i = 0; i < 30; i++)
				b.column(rng.nextInt(9), rng.nextInt(9), WOOD.get(rng.nextInt(WOOD.size())));
			var level = b.column(4, 4, Blocks.stack(Blocks.GRASS)).mark(new Marker(MarkerKind.HERO, 4, 4)).build();
			var inputs = new ArrayList<Input>();
			for (int leg = 0; leg < 30; leg++) {
				double way = rng.nextDouble(2 * Math.PI);
				for (int i = 0; i < 20; i++)
					inputs.add(new Input((float) Math.cos(way), (float) Math.sin(way), rng.nextInt(15) == 0));
			}
			highest = Math.max(highest, highestAgreed(level, inputs));
		}
		assertTrue(highest > Level.FLOOR_H + 1, "never got onto anything");
	}

	/** Along a row of trunks and past the corners of walls, pressed against them from every side: where a round body gives way. */
	@Test
	void serverAndPredictionAgreeAlongTrunksAndCorners() {
		var b = Level.builder(11, 9);
		for (int f = 0; f < 11; f++) for (int g = 0; g < 9; g++) b.column(f, g, Blocks.stack(Blocks.GRASS));
		for (int f = 1; f < 10; f++) b.column(f, 6, WOOD.get(0));
		for (int f = 1; f < 10; f += 3) b.column(f, 2, Blocks.stack(Blocks.GRASS, Blocks.WALL));
		var level = b.mark(new Marker(MarkerKind.HERO, 5, 4)).build();
		var inputs = new ArrayList<Input>();
		for (int angle = 0; angle < 360; angle += 7) {
			// There and back along each way, a little off it, so it goes on along what it meets.
			for (int turn : new int[]{0, 160}) {
				double way = Math.toRadians(angle + turn);
				for (int i = 0; i < 40; i++) inputs.add(new Input((float) Math.cos(way), (float) Math.sin(way), false));
			}
		}
		assertEquals(Level.FLOOR_H, highestAgreed(level, inputs), "it never leaves the ground");
	}

	/** The highest a hero got that walked {@code level} by {@code inputs}, on the server and predicted alike. */
	private static float highestAgreed(Level level, List<Input> inputs) {
		var world = new World()
				.addSystem(new PlayerInputSystem(level))
				.addSystem(new PhysicsSystem(level));
		var spawn = level.heroSpawns().first();
		var hero = Hero.spawn(world, Heroes.PALADIN, spawn.x, spawn.y,
				new SkillsComponent(SkillTrees.of(HeroClass.PALADIN), SkillTrees.START_POINTS),
				Presets.MAXED.startFor(HeroClass.PALADIN).newInventory());
		var serverPos = hero.getComponent(TransformComponent.class).orElseThrow().pos;
		var params = Movers.of(hero);

		var pos = new Vector3(serverPos);
		var vel = new Vector3();
		float highest = pos.z;
		for (int tick = 0; tick < inputs.size(); tick++) {
			var in = inputs.get(tick);
			var server = hero.getComponent(PlayerInputComponent.class).orElseThrow();
			server.move.set(in.moveF, in.moveG);
			server.jumps = in.jump ? 1 : 0;
			world.update(Network.TICK);

			Movement.step(level, pos, vel, in.moveF, in.moveG, in.jump, new AirJumps(), null, Network.TICK, params);

			assertEquals(serverPos.x, pos.x, 1e-6f, "f at tick " + tick);
			assertEquals(serverPos.y, pos.y, 1e-6f, "g at tick " + tick);
			assertEquals(serverPos.z, pos.z, 1e-6f, "h at tick " + tick);
			assertEquals(hero.getComponent(VelocityComponent.class).orElseThrow().v.z, vel.z, 1e-6f, "vh at tick " + tick);
			highest = Math.max(highest, pos.z);
		}
		return highest;
	}

	@Test
	void dashOverridesWalking() {
		var params = new Movement.Params(4, 9, 0, 30, Hitbox.ACTOR);
		var pos = new Vector3(2, 2, Level.FLOOR_H);
		var vel = new Vector3();
		Movement.step(LEVEL, pos, vel, 1, 0, false, new AirJumps(), new Vector2(0, 5), Network.TICK, params);
		assertEquals(0, vel.x, 0);
		assertEquals(5, vel.y, 0);
	}

	@Test
	void serverAndPredictionAgreeOnALeap() {
		for (var target : List.of(new Vector2(5, 1), new Vector2(1.5f, 1), new Vector2(7, 4), new Vector2(1, 1)))
			assertTrue(highestAgreed(Abilities.INTERCEPT, target) > Level.FLOOR_H + 0.3f, "there is an arc");
	}

	/** Up to the hill, a wall and a corner, straight and at an angle. */
	@Test
	void serverAndPredictionAgreeOnAHook() {
		for (var target : List.of(new Vector2(5, 2.2f), new Vector2(7, 4), new Vector2(1, 9), new Vector2(2, 5),
				new Vector2(1.7f, 4)))
			highestAgreed(Abilities.GRAPPLING_HOOK, target);
	}

	/** Over open ground to a near and a far cursor, straight and at an angle, and down from the hill. */
	@Test
	void serverAndPredictionAgreeOnAHookThatHoldsNothing() {
		for (var target : List.of(new Vector2(2.3f, 1), new Vector2(6.5f, 1), new Vector2(6, 1.4f), new Vector2(1, 3.7f)))
			highestAgreed(Abilities.GRAPPLING_HOOK, target);
		for (var target : List.of(new Vector2(6.5f, 3), new Vector2(6, 1)))
			assertTrue(highestAgreed(Abilities.GRAPPLING_HOOK, new Vector2(4, 3), target) > Level.FLOOR_H + 1,
					"it starts on the hill");
	}

	/** Onto the hill, straight, from beside it and at an angle, though its side stops the hero at first. */
	@Test
	void serverAndPredictionAgreeOnHighGround() {
		for (var from : List.of(new Vector2(1, 3), new Vector2(2.1f, 3), new Vector2(1, 1)))
			assertTrue(highestAgreed(Abilities.GRAPPLING_HOOK, from, new Vector2(3, 3), new HighGround(2))
					> Level.FLOOR_H + 1.3f, "there is an arc");
	}

	private static float highestAgreed(Ability ability, Vector2 target) {
		return highestAgreed(ability, new Vector2(1, 1), target);
	}

	/**
	 * Casts {@code ability}, which dashes at once or soon, at {@code target} and checks that server and prediction agree
	 * all the way. The client learns of the dash from the snapshot after its first tick, and predicts the rest. Returns
	 * the highest the hero got.
	 */
	private static float highestAgreed(Ability ability, Vector2 from, Vector2 target, AbilityUpgrade... upgrades) {
		var world = new World()
				.addSystem(new PlayerInputSystem(LEVEL))
				.addSystem(new HookSystem(LEVEL))
				.addSystem(new DashSystem(LEVEL, new HitResolver(new SplittableRandom(1))))
				.addSystem(new PhysicsSystem(LEVEL));
		var hero = Hero.spawn(world, Heroes.PALADIN, from.x, from.y,
				new SkillsComponent(SkillTrees.of(HeroClass.PALADIN), SkillTrees.START_POINTS),
				Presets.MAXED.startFor(HeroClass.PALADIN).newInventory());
		var serverPos = hero.getComponent(TransformComponent.class).orElseThrow().pos;
		var serverVel = hero.getComponent(VelocityComponent.class).orElseThrow().v;
		var params = Movers.of(hero);
		hero.getComponent(PlayerInputComponent.class).orElseThrow().move.set(0, 1);

		for (var upgrade : upgrades) hero.getComponent(AbilitiesComponent.class).orElseThrow().upgrade(upgrade);

		ability.cast(world, hero, new Vector3(target, Level.FLOOR_H));
		world.update(Network.TICK);
		for (int i = 0; i < 60 && !hero.hasComponent(DashComponent.class); i++) world.update(Network.TICK);
		var pos = new Vector3(serverPos);
		var vel = new Vector3(serverVel);
		var running = hero.getComponent(DashComponent.class).orElseThrow();
		// As snapshots send it: a block in its way leaves the hero none of it.
		var dash = new Vector2(running.dir).scl(running.speed);
		int left = Math.round(hero.getComponent(DashComponent.class).orElseThrow().timeLeft(Network.TICK) / Network.TICK);
		float highest = pos.z;
		for (int tick = 0; tick < left; tick++) {
			world.update(Network.TICK);
			Movement.step(LEVEL, pos, vel, 0, 1, false, new AirJumps(), dash, Network.TICK, params);
			assertEquals(serverPos.x, pos.x, 1e-6f, target + " f at tick " + tick);
			assertEquals(serverPos.y, pos.y, 1e-6f, target + " g at tick " + tick);
			assertEquals(serverPos.z, pos.z, 1e-6f, target + " h at tick " + tick);
			assertTrue(hero.hasComponent(DashComponent.class), "it lasts as long as it said");
			highest = Math.max(highest, pos.z);
		}
		world.update(Network.TICK);
		assertFalse(hero.hasComponent(DashComponent.class));
		return highest;
	}

	@Test
	void wallsStopALeap() {
		var level = Level.parse(
				"######",
				"#P.#.#",
				"######");
		var world = new World()
				.addSystem(new DashSystem(level, new HitResolver(new SplittableRandom(1))))
				.addSystem(new PhysicsSystem(level));
		var spawn = level.heroSpawns().first();
		var hero = Hero.spawn(world, Heroes.PALADIN, spawn.x, spawn.y,
				new SkillsComponent(SkillTrees.of(HeroClass.PALADIN), SkillTrees.START_POINTS),
				Presets.MAXED.startFor(HeroClass.PALADIN).newInventory());
		var pos = hero.getComponent(TransformComponent.class).orElseThrow().pos;
		// From every distance, so the wall is met at every height of the arc, falling included.
		for (float from = 0.9f; from < 2.1f; from += 0.1f) {
			pos.set(from, spawn.y, Level.FLOOR_H);
			Abilities.INTERCEPT.cast(world, hero, new Vector3(from + 5, spawn.y, Level.FLOOR_H));
			for (int i = 0; i < 40; i++) world.update(Network.TICK);
			assertTrue(pos.x > 1.9f && pos.x < 2.5f, "from " + from + " stopped at " + pos.x);
		}
	}

	@Test
	void walksUpHalfStepsButNotFullOnes() {
		var level = Level.parse(
				"######",
				"#Pa..#",
				"#.1..#",
				"######");
		var params = new Movement.Params(4, 9, 0, 30, Hitbox.ACTOR);

		var half = new Vector3(1, 2, Level.FLOOR_H);
		var vel = new Vector3();
		for (int i = 0; i < 10; i++) Movement.step(level, half, vel, 1, 0, false, new AirJumps(), null, Network.TICK, params);
		assertEquals(Level.FLOOR_H + 0.5f, half.z, 1e-6f, "half step not climbed");

		var full = new Vector3(1, 1, Level.FLOOR_H);
		vel.setZero();
		for (int i = 0; i < 10; i++) Movement.step(level, full, vel, 1, 0, false, new AirJumps(), null, Network.TICK, params);
		assertEquals(Level.FLOOR_H, full.z, 1e-6f, "full step climbed without a jump");
		assertTrue(full.x < 1.5f, "walked into the full step");
	}

	@Test
	void orcHopsUpFullStep() {
		var level = Level.parse(
				"######",
				"#P1..#",
				"######");
		var world = new World()
				.addSystem(new HopSystem(level))
				.addSystem(new PhysicsSystem(level));
		var orc = EnemySpawner.spawn(world, Enemies.ORC, 1, 1);
		var pos = orc.getComponent(TransformComponent.class).orElseThrow().pos;
		var vel = orc.getComponent(VelocityComponent.class).orElseThrow().v;
		float previous = pos.z, biggestRise = 0;
		for (int i = 0; i < 40; i++) {
			vel.x = 2.5f;
			world.update(Network.TICK);
			biggestRise = Math.max(biggestRise, pos.z - previous);
			previous = pos.z;
		}
		assertEquals(Level.FLOOR_H + 1, pos.z, 1e-6f, "orc did not get up the full step");
		assertTrue(pos.x > 1.5f, "orc did not move onto the step");
		// A hop rises a little each tick; an instant step-up would lift it a whole block at once.
		assertTrue(biggestRise < 0.25f, "orc snapped up by " + biggestRise);
	}

	/** Walks right toward the hill, up its steps, jumps, walks into the far wall, then diagonally back down. */
	private static List<Input> script() {
		var inputs = new ArrayList<Input>();
		float d = (float) Math.sqrt(0.5);
		for (int i = 0; i < 40; i++) inputs.add(new Input(0, 1, false));
		for (int i = 0; i < 60; i++) inputs.add(new Input(1, 0, i == 30));
		for (int i = 0; i < 80; i++) inputs.add(new Input(1, 0, i % 25 == 0));
		for (int i = 0; i < 80; i++) inputs.add(new Input(-d, -d, i == 10));
		for (int i = 0; i < 30; i++) inputs.add(new Input(0, 0, false));
		return inputs;
	}
}
