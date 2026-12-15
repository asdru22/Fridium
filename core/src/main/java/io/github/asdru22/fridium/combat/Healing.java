package io.github.asdru22.fridium.combat;

import io.github.asdru22.fridium.components.combat.HealsTakenComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.ecs.Entity;

/**
 * The one place healing happens on the server, so clients hear of every heal.
 */
public final class Healing {
    private Healing() {
    }

    /**
     * Gives {@code target} back up to {@code amount} health, not above its maximum. The dead stay dead. What was
     * actually healed is kept in the target's {@link HealsTakenComponent}; nothing at full health.
     */
    public static void heal(Entity target, double amount) {
        target.getComponent(HealthComponent.class)
            .filter(health -> !health.isDead())
            .ifPresent(health -> {
                double before = health.current();
                health.set(before + amount);
                double healed = health.current() - before;
                if (healed > 0) target.getOrAdd(HealsTakenComponent.class, HealsTakenComponent::new).amount += healed;
            });
    }
}
