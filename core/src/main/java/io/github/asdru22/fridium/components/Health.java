package io.github.asdru22.fridium.components;

import io.github.asdru22.fridium.ecs.Component;

public final class Health implements Component {
	private double current;

	public Health(double current) {
		this.current = current;
	}

	public double current() {
		return current;
	}

	public void hurt(double amount) {
		current = Math.max(0, current - amount);
	}

	public boolean isDead() {
		return current <= 0;
	}
}