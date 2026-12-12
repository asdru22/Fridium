package io.github.asdru22.fridium.combat;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.components.Attacker;
import io.github.asdru22.fridium.components.DamagePopup;
import io.github.asdru22.fridium.components.DamagePopupLink;
import io.github.asdru22.fridium.components.Health;
import io.github.asdru22.fridium.components.HitFlash;
import io.github.asdru22.fridium.components.Invulnerable;
import io.github.asdru22.fridium.components.Knockback;
import io.github.asdru22.fridium.components.Stats;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.stats.Stat;

import java.util.Optional;
import java.util.random.RandomGenerator;

public final class Combat {
	/** Seconds a target ignores further hits after being hit. */
	public static final float INVULNERABILITY = 0.15f;
	/** Seconds a hit target flashes white. */
	public static final float FLASH = 0.15f;
	/** Seconds the game freezes when a hit lands, and when a crit lands. */
	public static final float HITSTOP = 0.05f;
	public static final float CRIT_HITSTOP = 0.09f;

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

	public static boolean invulnerable(Entity e) {
		return e.getComponent(Invulnerable.class).filter(Invulnerable::active).isPresent();
	}

	/**
	 * Applies a hit with all its feedback: damage, invulnerability frames, a white flash, knockback of
	 * {@code knockback} tiles along {@code away}, a damage number and a short hitstop. Spawns an entity, so call it
	 * outside {@link World} iteration.
	 */
	public static void land(World world, Entity target, Hit hit, Vector2 away, float knockback) {
		applyHit(target, hit);
		world.freeze(hit.crit() ? CRIT_HITSTOP : HITSTOP);
		target.getOrAdd(Invulnerable.class, Invulnerable::new).grant(INVULNERABILITY);
		target.getOrAdd(HitFlash.class, HitFlash::new).trigger(FLASH);
		if (knockback > 0) target.getOrAdd(Knockback.class, Knockback::new).push(away, knockback);
		showDamage(world, target, hit);
	}

	private static void showDamage(World world, Entity target, Hit hit) {
		var link = target.getOrAdd(DamagePopupLink.class, DamagePopupLink::new);
		var popup = Optional.ofNullable(link.popup)
				.filter(DamagePopup::merging)
				.orElseGet(() -> {
					var p = new DamagePopup(target);
					world.spawn().addComponent(DamagePopup.class, p);
					link.popup = p;
					return p;
				});
		popup.add(hit);
	}

}
