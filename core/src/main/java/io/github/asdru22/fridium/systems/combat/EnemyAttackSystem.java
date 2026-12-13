package io.github.asdru22.fridium.systems.combat;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.combat.EnemyAttackComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.control.PlayerComponent;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.components.render.AnimatorComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.systems.ai.ChaseSystem;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * Runs {@link EnemyAttackComponent}s: an enemy within reach of its nearest living {@link PlayerComponent} turns to it and winds
 * up, standing still; when the wind-up ends and the nearest player is in reach, the hit lands through {@link Combat#land}, with the
 * same feedback as the player's hits. Dying cancels a wind-up; being knocked back does not, so an enemy under steady
 * hits can still strike back. Add it after
 * {@link ChaseSystem}, so the wind-up's standstill wins over the chase velocity.
 */
public final class EnemyAttackSystem implements GameSystem {
	private final RandomGenerator rng;
	private final List<Landing> landings = new ArrayList<>();
	private final Vector2 screenDir = new Vector2();
	/** The living players this frame, and their positions at the same index; reused between frames. */
	private final List<Entity> players = new ArrayList<>();
	private final List<Vector3> positions = new ArrayList<>();
	/** The player the enemy being run goes for, and its position; null if none is alive. */
	private Entity player;
	private Vector3 target;

	public EnemyAttackSystem(RandomGenerator rng) {
		this.rng = rng;
	}

	@Override
	public void update(World world, float delta) {
		players.clear();
		positions.clear();
		world.eachEntity(PlayerComponent.class, TransformComponent.class, (e, p, t) -> {
			boolean alive = !e.hasComponent(DyingComponent.class) && e.getComponent(HealthComponent.class).map(h -> !h.isDead()).orElse(true);
			if (alive) {
				players.add(e);
				positions.add(t.pos);
			}
		});

		world.eachEntity(EnemyAttackComponent.class, TransformComponent.class, (e, attack, t) -> {
			attack.timer = Math.max(0, attack.timer - delta);
			int nearest = ChaseSystem.nearest(positions, t.pos);
			player = nearest < 0 ? null : players.get(nearest);
			target = nearest < 0 ? null : positions.get(nearest);
			// Knockback does not cancel or block a wind-up: otherwise steady hits keep an enemy from ever striking back.
			if (e.hasComponent(DyingComponent.class) || player == null) {
				attack.windupLeft = -1;
				return;
			}
			var offset = new Vector2(target.x - t.pos.x, target.y - t.pos.y);
			boolean inReach = offset.len() <= attack.reach;

			if (!attack.windingUp()) {
				if (!inReach || attack.timer > 0) return;
				attack.windupLeft = attack.windup;
				e.getComponent(AnimatorComponent.class).ifPresent(a -> a.play(AnimatorComponent.Action.ATTACK));
				e.getComponent(FacingComponent.class).ifPresent(f -> {
					Iso.worldToScreenDir(offset, screenDir);
					f.direction = f.direction.toward(screenDir.x, screenDir.y);
				});
			}

			e.getComponent(VelocityComponent.class).ifPresent(v -> v.v.set(0, 0, v.v.z));
			attack.windupLeft -= delta;
			if (attack.windingUp()) return;

			attack.windupLeft = -1;
			attack.timer = attack.cooldown;
			if (!inReach || Combat.invulnerable(player)) return;
			var away = offset.isZero() ? new Vector2(1, 0) : offset;
			Combat.attack(e, rng).ifPresent(hit -> landings.add(new Landing(player, hit, away, attack.knockback)));
		});

		for (var l : landings) Combat.land(world, l.target, l.hit, l.away, l.knockback);
		landings.clear();
	}

	private record Landing(Entity target, Hit hit, Vector2 away, float knockback) {
	}
}
