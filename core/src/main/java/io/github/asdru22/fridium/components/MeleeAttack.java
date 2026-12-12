package io.github.asdru22.fridium.components;

import io.github.asdru22.fridium.combat.Weapon;
import io.github.asdru22.fridium.ecs.Component;

/**
 * Attacks on left click toward the entity's {@link Aim}, at most once every {@code cooldown} seconds. Every entity
 * with {@link Health} inside the weapon's shape is hit. The shape comes from {@code weapon}; its reach, the knockback
 * and the damage come from the entity's {@link Stats} (equip the weapon there too), and the hit kind from its
 * {@link Attacker}.
 */
public final class MeleeAttack implements Component {
	public final Weapon weapon;
	public final float cooldown;
	/** Seconds until the next attack is allowed. */
	public float timer;

	public MeleeAttack(Weapon weapon, float cooldown) {
		this.weapon = weapon;
		this.cooldown = cooldown;
	}
}
