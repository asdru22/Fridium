package io.github.asdru22.fridium.systems.input;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.components.combat.RangedAttackComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.render.AnimatorComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.Collision;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.systems.combat.ProjectileSystem;

import java.util.ArrayList;
import java.util.List;

/**
 * When their player attacks ({@link RangedAttackComponent#queued}, set by {@link PlayerInputSystem}), entities with
 * {@link RangedAttackComponent} and {@link AimComponent} shoot an arrow toward their aim. The arrow is a
 * {@link Projectile} entity that {@link ProjectileSystem} lands. It flies in an arc under {@link #GRAVITY}, launched
 * just steep enough to come down {@link Stat#RANGE} tiles away, and pushes targets by {@link Stat#KNOCKBACK}. When the aim
 * point is higher or lower than the shooter, the arc tilts by the difference, so the arrow passes the target at the
 * height it would on flat ground instead of flying over or into it.
 */
public final class ShootInputSystem implements GameSystem {
	/** How high above the shooter's feet arrows leave the bow, in tiles. */
	private static final float LAUNCH_HEIGHT = 0.6f;
	/**
	 * How far ahead of the shooter, along the aim, arrows start, in tiles. Starting on the shooter's own spot would tie
	 * their draw depth, putting the arrow in front even when shot away from the camera.
	 */
	private static final float LAUNCH_AHEAD = 0.35f;
	/** Tiles per second squared pulling arrows down: lower than actors' so arrows fly flat and far. */
	public static final float GRAVITY = 12;
	/**
	 * Closest the tilt treats a target as, in tiles. The tilt is the height difference over the time to the target, so
	 * a target right beside the shooter would launch the arrow nearly straight up or down.
	 */
	private static final float MIN_TILT_DISTANCE = 1;

	private final Level level;

	private final Vector2 screenDir = new Vector2();
	/** Arrows to spawn after iterating, because spawning while iterating would change the entity list. */
	private final List<Shot> shots = new ArrayList<>();

	public ShootInputSystem(Level level) {
		this.level = level;
	}

	@Override
	public void update(World world, float delta) {
		// A click during the cooldown stays queued and is acted on when it ends, so clicking early is never lost.
		world.each(RangedAttackComponent.class, r -> r.timer = Math.max(0, r.timer - delta));

		world.eachEntity(RangedAttackComponent.class, TransformComponent.class, (shooter, ranged, at) -> {
			if (!ranged.queued || ranged.timer > 0) return;
			var aim = shooter.getComponent(AimComponent.class);
			var cooldown = Combat.cooldown(shooter);
			if (aim.isEmpty() || cooldown.isEmpty()) return;
			var dir = new Vector2(aim.get().dir).nor();

			ranged.queued = false;
			ranged.timer = cooldown.get();
			shooter.getComponent(AnimatorComponent.class).ifPresent(a -> a.play(AnimatorComponent.Action.ATTACK));
			shooter.getComponent(FacingComponent.class).ifPresent(f -> {
				Iso.worldToScreenDir(dir, screenDir);
				f.direction = f.direction.toward(screenDir.x, screenDir.y);
			});

			var stats = shooter.getComponent(StatsComponent.class);
			float range = stats.map(s -> s.value(Stat.RANGE)).orElse(0.0).floatValue();
			float knockback = stats.map(s -> s.value(Stat.KNOCKBACK)).orElse(0.0).floatValue();
			// Upward speed that brings the arrow back to the floor after flying `range` tiles.
			float flight = Math.max(range - LAUNCH_AHEAD, 0.1f) / ranged.speed;
			float lift = (GRAVITY * flight * flight / 2 - LAUNCH_HEIGHT) / flight;
			// Tilt: shifts the arrow's height when it reaches the target by exactly the drop or rise to the ground there.
			var target = aim.get().target;
			float distance = Vector2.dst(at.pos.x, at.pos.y, target.x, target.y);
			float toTarget = Math.min(Math.max(distance, MIN_TILT_DISTANCE) - LAUNCH_AHEAD, range - LAUNCH_AHEAD);
			if (toTarget > 0) {
				float drop = Collision.ground(level, target.x, target.y) - at.pos.z;
				lift += drop / (toTarget / ranged.speed);
			}
			var start = new Vector3(at.pos.x + dir.x * LAUNCH_AHEAD, at.pos.y + dir.y * LAUNCH_AHEAD,
					at.pos.z + LAUNCH_HEIGHT);
			var vel = new Vector3(dir.x * ranged.speed, dir.y * ranged.speed, lift);
			shots.add(new Shot(shooter, start, vel, dir, knockback));
		});

		for (var s : shots) {
			ProjectileSystem.spawnArrow(world, s.shooter, s.start, s.vel, s.dir, s.knockback, GRAVITY);
		}
		shots.clear();
	}


	private record Shot(Entity shooter, Vector3 start, Vector3 vel, Vector2 dir, float knockback) {
	}
}
