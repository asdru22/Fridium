package io.github.asdru22.fridium.components.combat;

import io.github.asdru22.fridium.combat.Weapon;
import io.github.asdru22.fridium.ecs.Component;

/**
 * Attacks on left click toward the entity's {@link Aim}, at most as often as its {@link io.github.asdru22.fridium.stats.Stat#ATTACK_SPEED}
 * allows. Every entity
 * with {@link HealthComponent} inside the weapon's shape is hit. The shape comes from {@code weapon}; its reach, the knockback
 * and the damage come from the entity's {@link StatsComponent} (equip the weapon there too), and the hit kind from its
 * {@link AttackerComponent}.
 */
public final class MeleeAttackComponent implements Component {
	public final Weapon weapon;
	/** Seconds until the next attack is allowed. */
	public float timer;
	/** A click not yet acted on: it attacks as soon as the timer runs out. Holds one click at most. */
	public boolean queued;

	public MeleeAttackComponent(Weapon weapon) {
		this.weapon = weapon;
	}
}
