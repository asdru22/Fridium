package io.github.asdru22.fridium.components.combat;

import io.github.asdru22.fridium.ecs.Component;

/**
 * A shield over an entity's health: hits empty it before they touch health
 * ({@link io.github.asdru22.fridium.combat.HitResolver}). Gone once it is empty or its time is over
 * ({@link io.github.asdru22.fridium.systems.combat.AbsorbSystem}). Clients get a copy of {@link #amount}, drawn on the
 * health bar.
 */
public final class AbsorbComponent implements Component {
    /**
     * Damage it still takes.
     */
    public double amount;
    /**
     * Seconds until it is gone; server side only.
     */
    public float left;

    public AbsorbComponent(double amount, float seconds) {
        this.amount = amount;
        this.left = seconds;
    }

    /**
     * Takes as much of {@code damage} as it can and returns the rest.
     */
    public double absorb(double damage) {
        double taken = Math.min(amount, damage);
        amount -= taken;
        return damage - taken;
    }

    /**
     * How much it adds to {@code health}, as a fraction of its maximum.
     */
    public float share(HealthComponent health) {
        return health.max() <= 0 ? 0 : (float) (amount / health.max());
    }
}
