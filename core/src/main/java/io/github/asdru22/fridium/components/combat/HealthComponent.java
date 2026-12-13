package io.github.asdru22.fridium.components.combat;

import io.github.asdru22.fridium.ecs.Component;

public final class HealthComponent implements Component {
	private final double max;
	private double current;

	/** Starts at full health. */
	public HealthComponent(double max) {
		this.max = max;
		this.current = max;
	}

	public double current() {
		return current;
	}

	public double max() {
		return max;
	}

	/** Current health as a fraction of the maximum, from 0 to 1. */
	public float fraction() {
		return max <= 0 ? 0 : (float) Math.clamp(current / max, 0, 1);
	}

	public void hurt(double amount) {
		current = Math.max(0, current - amount);
	}

	/** Sets the current health, clamped to 0 and the maximum: for clients copying the server's value. */
	public void set(double value) {
		current = Math.clamp(value, 0, max);
	}

	public boolean isDead() {
		return current <= 0;
	}
}
