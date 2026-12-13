package io.github.asdru22.fridium.components.ability;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Mana spent on abilities. Like {@link Health}, the maximum is fixed when made, from
 * {@link io.github.asdru22.fridium.stats.Stat#MAX_MANA}; {@link io.github.asdru22.fridium.systems.ManaSystem} refills
 * it by {@link io.github.asdru22.fridium.stats.Stat#MANA_REGEN} per second.
 */
public final class ManaComponent implements Component {
	private final double max;
	private double current;

	/** Starts full. */
	public ManaComponent(double max) {
		this.max = max;
		this.current = max;
	}

	public double current() {
		return current;
	}

	public double max() {
		return max;
	}

	/** Current mana as a fraction of the maximum, from 0 to 1. */
	public float fraction() {
		return max <= 0 ? 0 : (float) Math.clamp(current / max, 0, 1);
	}

	/** Spends {@code amount} if there is that much and returns true; otherwise spends nothing and returns false. */
	public boolean spend(double amount) {
		if (current < amount) return false;
		current -= amount;
		return true;
	}

	/** Sets the current mana, clamped to 0 and the maximum: for clients copying the server's value. */
	public void set(double value) {
		current = Math.clamp(value, 0, max);
	}

	public void restore(double amount) {
		current = Math.min(max, current + amount);
	}
}
