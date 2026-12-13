package io.github.asdru22.fridium.systems;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasSprite;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.components.Gravity;
import io.github.asdru22.fridium.components.GroundDepth;
import io.github.asdru22.fridium.components.Shadow;
import io.github.asdru22.fridium.components.Visual;
import io.github.asdru22.fridium.components.Health;
import io.github.asdru22.fridium.components.Projectile;
import io.github.asdru22.fridium.components.Transform;
import io.github.asdru22.fridium.components.Velocity;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.ArrowSprites;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * Lands {@link Projectile}s. {@link PhysicsSystem} moves them by their {@link Velocity} and {@link Gravity}; here a
 * flying arrow turns to point along its velocity and hits the first living, vulnerable entity with {@link Health} it
 * overlaps, other than its shooter, through {@link Combat#land} with the shooter's damage and crit roll. An arrow that
 * reaches the floor sticks there for {@link #STICK_TIME} seconds, then despawns. Add it after {@link PhysicsSystem}.
 */
public final class ProjectileSystem implements GameSystem {
	/** How wide a target counts as, in tiles, plus the arrow's own width. */
	private static final float HIT_RADIUS = 0.35f;
	private static final float STICK_TIME = 1.2f;
	/** How tall a target counts as, in tiles above its feet: arrows passing higher miss, like ones falling from the sky. */
	private static final float HIT_HEIGHT = 1.5f;

	private final RandomGenerator rng;
	private final ArrowSprites arrows;
	/** Hits found this frame, landed after iterating because landing spawns popup entities. */
	private final List<Landing> landings = new ArrayList<>();

	public ProjectileSystem(RandomGenerator rng, ArrowSprites arrows) {
		this.rng = rng;
		this.arrows = arrows;
	}

	/** Turns the arrow's sprite toward {@code vel}, a velocity in tiles per second, as it looks on screen. */
	public static void point(Projectile p, Vector3 vel, ArrowSprites arrows) {
		float dx = (vel.x - vel.y) * 2 * Iso.UNIT;
		float dy = (vel.x + vel.y) * Iso.UNIT + vel.z * 2 * Iso.UNIT;
		p.sprite.setRegion(arrows.pointing(dx, dy));
	}

	/**
	 * Spawns an arrow at {@code start} flying at {@code vel} under {@code gravity}, pushing what it hits by
	 * {@code knockback} tiles along {@code dir}. Call outside {@link World} iteration.
	 */
	public static void spawnArrow(World world, ArrowSprites arrows, Entity shooter, Vector3 start, Vector3 vel,
	                              Vector2 dir, float knockback, float gravity) {
		var velocity = new Velocity();
		velocity.v.set(vel);
		var sprite = new AtlasSprite(arrows.pointing(1, 0));
		var projectile = new Projectile(shooter, dir, knockback, sprite);
		point(projectile, vel, arrows);
		world.spawn()
				.addComponent(Transform.class, new Transform(start.x, start.y, start.z))
				.addComponent(Velocity.class, velocity)
				.addComponent(Gravity.class, new Gravity(gravity))
				.addComponent(Projectile.class, projectile)
				.addComponent(GroundDepth.class, new GroundDepth())
				.addComponent(Shadow.class, new Shadow(3.6f, 0))
				.addComponent(Visual.class, Visual.of(new Animation<>(1f, Array.with(sprite)), Visual.ACTOR));
	}

	@Override
	public void update(World world, float delta) {
		world.eachEntity(Projectile.class, Transform.class, (arrow, p, at) -> {
			if (!p.flying()) {
				p.stuck += delta;
				if (p.stuck >= STICK_TIME) world.despawn(arrow);
				return;
			}
			if (PhysicsSystem.onFloor(at)) {
				// Keep the pitch of the last frame in the air, so it stays nose-down in the ground.
				at.pos.z = PhysicsSystem.FLOOR_H;
				arrow.removeComponent(Velocity.class).removeComponent(Gravity.class);
				p.stuck = 0;
				return;
			}
			arrow.getComponent(Velocity.class).ifPresent(v -> point(p, v.v, arrows));
			world.eachEntity(Health.class, Transform.class, (target, health, t) -> {
				if (target == p.shooter || health.isDead() || Combat.invulnerable(target)) return;
				if (landings.stream().anyMatch(l -> l.arrow == arrow)) return;
				if (Vector2.dst(at.pos.x, at.pos.y, t.pos.x, t.pos.y) > HIT_RADIUS) return;
				if (at.pos.z > t.pos.z + HIT_HEIGHT) return;
				landings.add(new Landing(arrow, p, target));
			});
		});

		for (var l : landings) {
			world.despawn(l.arrow);
			Combat.attack(l.p.shooter, rng).ifPresent(hit -> {
				Combat.land(world, l.target, hit, new Vector2(l.p.dir), l.p.knockback);
				l.target.getComponent(Health.class).ifPresent(health -> Gdx.app.log("Combat",
						"arrow %.1f%s, target health %.1f"
								.formatted(hit.amount(), hit.crit() ? " (crit)" : "", health.current())));
			});
		}
		landings.clear();
	}

	private record Landing(Entity arrow, Projectile p, Entity target) {
	}
}
