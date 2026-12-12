package io.github.asdru22.fridium.stats;

public enum Stat {
	MAX_HEALTH(1),
	DAMAGE(0),
	CRIT_CHANCE(0),
	CRIT_MULTIPLIER(0),
	DEFENSE(0),
	DODGE_CHANCE(0),
	/** Reach of the weapon's {@link io.github.asdru22.fridium.combat.AttackShape}, in tiles. */
	RANGE(0),
	/** Distance a hit pushes its target, in tiles. */
	KNOCKBACK(0);

	final double min;

	Stat(double min) {
		this.min = min;
	}

	public double clamp(double v) {
		return Math.max(v, min); // dont really care about max rn
	}
}