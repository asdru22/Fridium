package io.github.asdru22.fridium.components;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Lets a {@link ChaseAI} enemy strike the {@link Player} once it is within {@code reach} tiles. The attack winds up
 * for {@code windup} seconds, playing the attack animation, and only lands if the player is still in reach, so it can
 * be dodged. Then it waits {@code cooldown} seconds. Damage and crits come from the entity's {@link Stats}, the hit
 * kind from its {@link Attacker}. {@link io.github.asdru22.fridium.systems.EnemyAttackSystem} drives it.
 */
public final class EnemyAttack implements Component {
	public final float reach;
	public final float windup;
	public final float cooldown;
	public final float knockback;

	/** Seconds until the next attack may start. */
	public float timer;
	/** Seconds left in the current wind-up; negative when not winding up. */
	public float windupLeft = -1;

	public EnemyAttack(float reach, float windup, float cooldown, float knockback) {
		this.reach = reach;
		this.windup = windup;
		this.cooldown = cooldown;
		this.knockback = knockback;
	}

	public boolean windingUp() {
		return windupLeft >= 0;
	}
}
