package io.github.asdru22.fridium.components.combat;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Shoots an arrow on left click toward the entity's {@link Aim}, at most as often as its
 * {@link io.github.asdru22.fridium.stats.Stat#ATTACK_SPEED} allows. The
 * arrow flies at {@code speed} tiles per second; how far it flies, its knockback and its damage come from the entity's
 * {@link StatsComponent}, and the hit kind from its {@link AttackerComponent}.
 */
public final class RangedAttackComponent implements Component {
	public final float speed;
	/** Seconds until the next shot is allowed. */
	public float timer;
	/** A click not yet acted on: it shoots as soon as the timer runs out. Holds one click at most. */
	public boolean queued;

	public RangedAttackComponent(float speed) {
		this.speed = speed;
	}
}
