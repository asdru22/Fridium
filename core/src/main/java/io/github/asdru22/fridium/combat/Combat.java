package io.github.asdru22.fridium.combat;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.components.camera.CameraShakeComponent;
import io.github.asdru22.fridium.components.camera.CameraTargetComponent;
import io.github.asdru22.fridium.components.combat.AttackerComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.InvulnerableComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.physics.KnockbackComponent;
import io.github.asdru22.fridium.components.render.DamagePopupComponent;
import io.github.asdru22.fridium.components.render.DamagePopupLinkComponent;
import io.github.asdru22.fridium.components.render.HealthBarComponent;
import io.github.asdru22.fridium.components.render.HitFlashComponent;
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
	/** Hitstop and knockback multiplier of the hit that kills, so a kill reads as heavier than a hit. */
	public static final float KILL_HITSTOP = 0.16f;
	public static final float KILL_KNOCKBACK = 2f;
	/** Hitstop is off for now; set true to freeze the game on hits again. */
	public static final boolean HITSTOP_ENABLED = false;
	/** Camera shake when the camera target is hit: radius in world pixels and seconds. */
	public static final float SHAKE = 2f;
	public static final float SHAKE_TIME = 0.2f;

	private Combat() {
	}

	public static Optional<Hit> attack(Entity e, RandomGenerator rng) {
		return e.with(StatsComponent.class, AttackerComponent.class, (s, a) -> {
			var crit = rng.nextDouble() < s.get(Stat.CRIT_CHANCE).orElse(0.0);
			return s.damage(crit).map(d -> new Hit(d, crit, a.kind()));
		});
	}

	/**
	 * A hit from an ability of {@code caster} that deals {@code base} flat damage, scaled by its
	 * {@link Stat#ABILITY_DAMAGE}. Never crits.
	 */
	public static Hit abilityHit(Entity caster, double base) {
		double amount = caster.getComponent(StatsComponent.class).map(s -> s.abilityDamage(base)).orElse(base);
		return new Hit(amount, false, Hit.Kind.MAGIC);
	}

	/**
	 * Seconds the entity must wait after an attack, from its {@link Stat#ATTACK_SPEED}; empty if it cannot attack.
	 */
	public static Optional<Float> cooldown(Entity e) {
		return e.getComponent(StatsComponent.class)
				.map(s -> s.value(Stat.ATTACK_SPEED))
				.filter(speed -> speed > 0)
				.map(speed -> (float) (1 / speed));
	}

	public static void applyHit(Entity target, Hit hit) {
		target.getComponent(HealthComponent.class).ifPresent(h -> h.hurt(hit.amount()));
	}

	public static boolean invulnerable(Entity e) {
		return e.getComponent(InvulnerableComponent.class).filter(InvulnerableComponent::active).isPresent();
	}

	/**
	 * Applies a hit with all its feedback: damage, invulnerability frames, a white flash, knockback of
	 * {@code knockback} tiles along {@code away}, the target's health bar, a damage number, a camera shake if the target is
	 * the {@link CameraTargetComponent}, and a short hitstop if {@link #HITSTOP_ENABLED}. A killing hit freezes longer and knocks
	 * back further. Spawns an entity, so call it
	 * outside {@link World} iteration.
	 */
	public static void land(World world, Entity target, Hit hit, Vector2 away, float knockback) {
		applyHit(target, hit);
		boolean kill = target.getComponent(HealthComponent.class).filter(HealthComponent::isDead).isPresent();
		if (HITSTOP_ENABLED) world.freeze(kill ? KILL_HITSTOP : hit.crit() ? CRIT_HITSTOP : HITSTOP);
		if (target.getComponent(CameraTargetComponent.class).isPresent())
			target.getOrAdd(CameraShakeComponent.class, CameraShakeComponent::new).trigger(SHAKE, SHAKE_TIME);
		if (kill) knockback *= KILL_KNOCKBACK;
		target.getOrAdd(InvulnerableComponent.class, InvulnerableComponent::new).grant(INVULNERABILITY);
		target.getOrAdd(HitFlashComponent.class, HitFlashComponent::new).trigger(FLASH);
		target.getComponent(HealthBarComponent.class).ifPresent(HealthBarComponent::reveal);
		if (knockback > 0) target.getOrAdd(KnockbackComponent.class, KnockbackComponent::new).push(away, knockback);
		showDamage(world, target, hit);
	}

	private static void showDamage(World world, Entity target, Hit hit) {
		var link = target.getOrAdd(DamagePopupLinkComponent.class, DamagePopupLinkComponent::new);
		var popup = Optional.ofNullable(link.popup)
				.filter(DamagePopupComponent::merging)
				.orElseGet(() -> {
					var p = new DamagePopupComponent(target);
					world.spawn().addComponent(DamagePopupComponent.class, p);
					link.popup = p;
					return p;
				});
		popup.add(hit);
	}

}
