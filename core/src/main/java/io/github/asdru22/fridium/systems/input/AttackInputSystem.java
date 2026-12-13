package io.github.asdru22.fridium.systems.input;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Buttons;
import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.MeleeAttackComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.render.AnimatorComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.stats.Stat;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * On left click, entities with {@link MeleeAttackComponent} and {@link AimComponent} attack toward their aim and hit every entity with
 * {@link HealthComponent} inside the weapon's shape, sized by the attacker's {@link Stat#RANGE}. Each target gets its own
 * damage and crit roll, then {@link Combat#land} applies it with knockback ({@link Stat#KNOCKBACK}), invulnerability
 * frames, a flash and a damage number. Invulnerable targets are skipped.
 */
public final class AttackInputSystem implements GameSystem {
	/** How wide a target counts as, in tiles. A Hitbox component would replace this later. */
	private static final float TARGET_RADIUS = 0.3f;

	private final RandomGenerator rng;
	private final Vector2 offset = new Vector2();
	private final Vector2 screenDir = new Vector2();
	/** Hits found this frame, landed after iterating because landing spawns popup entities. */
	private final List<Landing> landings = new ArrayList<>();

	public AttackInputSystem(RandomGenerator rng) {
		this.rng = rng;
	}

	@Override
	public void update(World world, float delta) {
		boolean click = Gdx.input.isButtonJustPressed(Buttons.LEFT);
		world.eachEntity(MeleeAttackComponent.class, (e, m) -> {
			m.timer = Math.max(0, m.timer - delta);
			// A click during the cooldown is kept and acted on when it ends, so clicking early is never lost.
			if (click && !AbilitiesComponent.takesClick(e)) m.queued = true;
		});

		world.eachEntity(MeleeAttackComponent.class, TransformComponent.class, (attacker, melee, at) -> {
			if (!melee.queued || melee.timer > 0) return;
			var aim = attacker.getComponent(AimComponent.class);
			var cooldown = Combat.cooldown(attacker);
			if (aim.isEmpty() || cooldown.isEmpty()) return;
			var dir = aim.get().dir;

			melee.queued = false;
			melee.timer = cooldown.get();
			attacker.getComponent(AnimatorComponent.class).ifPresent(a -> a.play(AnimatorComponent.Action.ATTACK));
			attacker.getComponent(FacingComponent.class).ifPresent(f -> {
				Iso.worldToScreenDir(dir, screenDir);
				f.direction = f.direction.toward(screenDir.x, screenDir.y);
			});

			var stats = attacker.getComponent(StatsComponent.class);
			float range = stats.map(s -> s.value(Stat.RANGE)).orElse(0.0).floatValue();
			float knockback = stats.map(s -> s.value(Stat.KNOCKBACK)).orElse(0.0).floatValue();

			world.eachEntity(HealthComponent.class, TransformComponent.class, (target, health, t) -> {
				if (target == attacker || health.isDead() || Combat.invulnerable(target)) return;
				offset.set(t.pos.x - at.pos.x, t.pos.y - at.pos.y);
				if (!melee.weapon.shape().hits(offset, dir, range, TARGET_RADIUS)) return;

				// Push away from the attacker; straight along the aim if they overlap exactly.
				var away = new Vector2(offset.isZero() ? dir : offset);
				Combat.attack(attacker, rng).ifPresent(hit -> landings.add(new Landing(target, hit, away, knockback)));
			});
		});

		for (var l : landings) {
			Combat.land(world, l.target, l.hit, l.away, l.knockback);
			l.target.getComponent(HealthComponent.class).ifPresent(health -> Gdx.app.log("Combat",
					"hit %.1f%s, target health %.1f"
							.formatted(l.hit.amount(), l.hit.crit() ? " (crit)" : "", health.current())));
		}
		landings.clear();
	}

	private record Landing(Entity target, Hit hit, Vector2 away, float knockback) {
	}
}
