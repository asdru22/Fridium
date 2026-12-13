package io.github.asdru22.fridium.systems.combat;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasSprite;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.ProjectileComponent;
import io.github.asdru22.fridium.components.physics.GravityComponent;
import io.github.asdru22.fridium.components.physics.GroundDepthComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.components.render.ShadowComponent;
import io.github.asdru22.fridium.components.render.VisualComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.ArrowSprites;
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.random.RandomGenerator;

/**
 * Lands {@link ProjectileComponent}s. {@link PhysicsSystem} moves them by their {@link VelocityComponent} and {@link GravityComponent}; here a
 * flying arrow turns to point along its velocity and hits the first living, vulnerable entity with {@link HealthComponent} it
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
	public static void point(ProjectileComponent p, Vector3 vel, ArrowSprites arrows) {
		float dx = (vel.x - vel.y) * 2 * Iso.UNIT;
		float dy = (vel.x + vel.y) * Iso.UNIT + vel.z * 2 * Iso.UNIT;
		p.sprite.setRegion(arrows.pointing(dx, dy));
	}

	/**
	 * Spawns an arrow at {@code start} flying at {@code vel} under {@code gravity}, pushing what it hits by
	 * {@code knockback} tiles along {@code dir}. It deals the shooter's own attack. Call outside {@link World} iteration.
	 */
	public static void spawnArrow(World world, ArrowSprites arrows, Entity shooter, Vector3 start, Vector3 vel,
	                              Vector2 dir, float knockback, float gravity) {
		spawnArrow(world, arrows, shooter, start, vel, dir, knockback, gravity, null);
	}

	/** Like {@link #spawnArrow(World, ArrowSprites, Entity, Vector3, Vector3, Vector2, float, float)}, but deals {@code hit} instead, unless it is null. */
	public static void spawnArrow(World world, ArrowSprites arrows, Entity shooter, Vector3 start, Vector3 vel,
	                              Vector2 dir, float knockback, float gravity, Hit hit) {
		var velocity = new VelocityComponent();
		velocity.v.set(vel);
		var sprite = new AtlasSprite(arrows.pointing(1, 0));
		var projectile = new ProjectileComponent(shooter, dir, knockback, sprite, hit);
		point(projectile, vel, arrows);
		world.spawn()
				.addComponent(TransformComponent.class, new TransformComponent(start.x, start.y, start.z))
				.addComponent(VelocityComponent.class, velocity)
				.addComponent(GravityComponent.class, new GravityComponent(gravity))
				.addComponent(ProjectileComponent.class, projectile)
				.addComponent(GroundDepthComponent.class, new GroundDepthComponent())
				.addComponent(ShadowComponent.class, new ShadowComponent(3.6f, Iso.FEET))
				.addComponent(VisualComponent.class, VisualComponent.of(new Animation<>(1f, Array.with(sprite)), VisualComponent.ACTOR));
	}

	@Override
	public void update(World world, float delta) {
		world.eachEntity(ProjectileComponent.class, TransformComponent.class, (arrow, p, at) -> {
			if (!p.flying()) {
				p.stuck += delta;
				if (p.stuck >= STICK_TIME) world.despawn(arrow);
				return;
			}
			if (PhysicsSystem.onFloor(at)) {
				// Keep the pitch of the last frame in the air, so it stays nose-down in the ground.
				at.pos.z = PhysicsSystem.FLOOR_H;
				arrow.removeComponent(VelocityComponent.class).removeComponent(GravityComponent.class);
				p.stuck = 0;
				return;
			}
			arrow.getComponent(VelocityComponent.class).ifPresent(v -> point(p, v.v, arrows));
			world.eachEntity(HealthComponent.class, TransformComponent.class, (target, health, t) -> {
				if (target == p.shooter || health.isDead() || Combat.invulnerable(target)) return;
				if (landings.stream().anyMatch(l -> l.arrow == arrow)) return;
				if (Vector2.dst(at.pos.x, at.pos.y, t.pos.x, t.pos.y) > HIT_RADIUS) return;
				if (at.pos.z > t.pos.z + HIT_HEIGHT) return;
				landings.add(new Landing(arrow, p, target));
			});
		});

		for (var l : landings) {
			world.despawn(l.arrow);
			var landed = l.p.hit != null ? Optional.of(l.p.hit) : Combat.attack(l.p.shooter, rng);
			landed.ifPresent(hit -> {
				Combat.land(world, l.target, hit, new Vector2(l.p.dir), l.p.knockback);
				l.target.getComponent(HealthComponent.class).ifPresent(health -> Gdx.app.log("Combat",
						"arrow %.1f%s, target health %.1f"
								.formatted(hit.amount(), hit.crit() ? " (crit)" : "", health.current())));
			});
		}
		landings.clear();
	}

	private record Landing(Entity arrow, ProjectileComponent p, Entity target) {
	}
}
