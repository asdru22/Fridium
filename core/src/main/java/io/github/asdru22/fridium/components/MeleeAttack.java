package io.github.asdru22.fridium.components;

import io.github.asdru22.fridium.combat.AttackShape;
import io.github.asdru22.fridium.ecs.Component;

/**
 * Attacks on left click toward the entity's {@link Aim}, at most once every {@code cooldown} seconds. Every entity
 * with {@link Health} inside {@code shape} is hit. Damage comes from the entity's {@link Stats} and {@link Attacker}.
 */
public final class MeleeAttack implements Component {
	public final AttackShape shape;
	public final float cooldown;
	/** Seconds until the next attack is allowed. */
	public float timer;

	public MeleeAttack(AttackShape shape, float cooldown) {
		this.shape = shape;
		this.cooldown = cooldown;
	}
}
