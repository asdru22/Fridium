package io.github.asdru22.fridium.systems.ability;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.components.ability.DashComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.systems.input.MovementInputSystem;
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;
import io.github.asdru22.fridium.systems.render.ParticleSystem;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * Drives {@link DashComponent}s: overrides the horizontal velocity with the dash's, and hits each living entity with
 * {@link HealthComponent} within {@link #HIT_RADIUS} tiles once per dash, through {@link Combat#land}. Removes the
 * component when the dash ends. Add it after {@link MovementInputSystem}, so WASD does not steer the dash, and before
 * {@link PhysicsSystem}, which moves the entity. Kicks up a {@link ParticleSystem#dashTrail} of dust every frame of the dash.
 */
public final class DashSystem implements GameSystem {
	/** How close a target must come to the dasher to be hit, in tiles. */
	private static final float HIT_RADIUS = 0.6f;

	/** Hits found this frame, landed after iterating because landing spawns popup entities. */
	private final List<Landing> landings = new ArrayList<>();
	/** Dust to kick up this frame, spawned after iterating: where, and the dash direction. */
	private final List<Trail> trails = new ArrayList<>();
	private final RandomGenerator rng;

	public DashSystem(RandomGenerator rng) {
		this.rng = rng;
	}

	@Override
	public void update(World world, float delta) {
		world.eachEntity(DashComponent.class, TransformComponent.class, (e, dash, at) -> {
			var vel = e.getComponent(VelocityComponent.class);
			if (dash.remaining <= 0) {
				vel.ifPresent(v -> v.v.set(0, 0, v.v.z));
				e.removeComponent(DashComponent.class);
				return;
			}
			dash.remaining -= delta;
			vel.ifPresent(v -> v.v.set(dash.dir.x * dash.speed, dash.dir.y * dash.speed, v.v.z));
			trails.add(new Trail(new Vector3(at.pos), dash.dir));

			world.eachEntity(HealthComponent.class, TransformComponent.class, (target, health, t) -> {
				if (target == e || health.isDead() || dash.struck.contains(target) || Combat.invulnerable(target)) return;
				if (Vector2.dst(at.pos.x, at.pos.y, t.pos.x, t.pos.y) > HIT_RADIUS) return;
				dash.struck.add(target);
				landings.add(new Landing(target, dash));
			});
		});

		for (var l : landings) {
			Combat.land(world, l.target, l.dash.hit, new Vector2(l.dash.dir), l.dash.knockback);
			l.target.getComponent(HealthComponent.class).ifPresent(health -> Gdx.app.log("Combat",
					"dash %.1f, target health %.1f".formatted(l.dash.hit.amount(), health.current())));
		}
		landings.clear();
		for (var t : trails) ParticleSystem.dashTrail(world, t.pos, t.dir, rng);
		trails.clear();
	}

	private record Trail(Vector3 pos, Vector2 dir) {
	}

	private record Landing(Entity target, DashComponent dash) {
	}
}
