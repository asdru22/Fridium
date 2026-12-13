package io.github.asdru22.fridium.components.ability;

import io.github.asdru22.fridium.components.Gauge;
import io.github.asdru22.fridium.ecs.Component;

/**
 * Mana spent on abilities. Like {@link io.github.asdru22.fridium.components.combat.HealthComponent}, the maximum is
 * read from {@link io.github.asdru22.fridium.stats.Stat#MAX_MANA} when made and when equipment changes;
 * {@link io.github.asdru22.fridium.systems.ability.ManaSystem} refills it by
 * {@link io.github.asdru22.fridium.stats.Stat#MANA_REGEN} per second.
 */
public final class ManaComponent extends Gauge implements Component {
    /**
     * Starts full.
     */
    public ManaComponent(double max) {
        super(max);
    }

    /**
     * Spends {@code amount} if there is that much and returns true; otherwise spends nothing and returns false.
     */
    public boolean spend(double amount) {
        if (current() < amount) return false;
        set(current() - amount);
        return true;
    }

    public void restore(double amount) {
        set(current() + amount);
    }
}
