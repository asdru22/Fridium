package io.github.asdru22.fridium.systems.ability;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.components.ability.DashComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.Collision;
import io.github.asdru22.fridium.systems.input.PlayerInputSystem;
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;

import java.util.ArrayList;
import java.util.List;

/**
 * Drives {@link DashComponent}s: overrides the horizontal velocity with the dash's, and hits each living entity with
 * {@link HealthComponent} within {@link #HIT_RADIUS} tiles once per dash, through {@link Combat#land}. Removes the
 * component when the dash ends. Add it after {@link PlayerInputSystem}, so movement input does not steer the dash, and
 * before {@link PhysicsSystem}, which moves the entity. Marks every tick of the dash that the entity is on the floor as
 * {@link DashComponent#dust}; clients see it in snapshots and kick up the dust themselves.
 */
public final class DashSystem implements GameSystem {
	/** How close a target must come to the dasher to be hit, in tiles. */
	private static final float HIT_RADIUS = 0.6f;

	/** Hits found this frame, landed after iterating because landing spawns popup entities. */
	private final List<Landing> landings = new ArrayList<>();
	private final Level level;

	public DashSystem(Level level) {
		this.level = level;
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
			// Checked every tick, so a dash through the air leaves no dust until it touches down.
			dash.dust = Collision.onGround(level, at.pos);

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
	}

	private record Landing(Entity target, DashComponent dash) {
	}
}
