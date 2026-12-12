package io.github.asdru22.fridium.combat;

import io.github.asdru22.fridium.components.Attacker;
import io.github.asdru22.fridium.components.Health;
import io.github.asdru22.fridium.components.Stats;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.stats.Stat;

import java.util.Optional;
import java.util.random.RandomGenerator;

public final class Combat {

	private Combat() {
	}

	public static Optional<Hit> attack(Entity e, RandomGenerator rng) {
		return e.with(Stats.class, Attacker.class, (s, a) -> {
			var crit = rng.nextDouble() < s.get(Stat.CRIT_CHANCE).orElse(0.0);
			return s.damage(crit).map(d -> new Hit(d, crit, a.kind()));
		});
	}

	public static void applyHit(Entity target, Hit hit) {
		target.getComponent(Health.class).ifPresent(h -> h.hurt(hit.amount()));
	}

	public static void singleTargetAttack(Entity source, Entity target, RandomGenerator rng) {
		var hit = attack(source, rng);
		hit.ifPresent(h -> applyHit(target, h));
	}
}