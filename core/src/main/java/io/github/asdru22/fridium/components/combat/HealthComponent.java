package io.github.asdru22.fridium.components.combat;

import io.github.asdru22.fridium.components.Gauge;
import io.github.asdru22.fridium.ecs.Component;

public final class HealthComponent extends Gauge implements Component {
    /**
     * Starts at full health.
     */
    public HealthComponent(double max) {
        super(max);
    }

    public void hurt(double amount) {
        set(current() - amount);
    }

    public boolean isDead() {
        return current() <= 0;
    }
}
