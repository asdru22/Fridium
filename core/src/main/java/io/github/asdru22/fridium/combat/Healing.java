package io.github.asdru22.fridium.combat;

import io.github.asdru22.fridium.components.combat.HealsTakenComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.UnhealableComponent;
import io.github.asdru22.fridium.ecs.Entity;

/**
 * The one place healing happens on the server, so clients hear of every heal and the {@link CombatRecord} of every
 * healer. One per {@link HitResolver}, reached through {@link HitResolver#healing}.
 */
public final class Healing {
    private final CombatRecord record;

    public Healing(CombatRecord record) {
        this.record = record;
    }

    /**
     * Gives {@code target} back up to {@code amount} health, not above its maximum. The dead stay dead,
     * a hero whose time stands still ({@link TimeStop}, in the lobby) as hurt as it came, and an
     * {@link UnhealableComponent} entity, such as a totem, gets nothing. What was
     * actually healed is kept in the target's {@link HealsTakenComponent}, and credited to the player of
     * {@code healer} ({@link Credit}), which may be null; nothing at full health.
     */
    public void heal(Entity healer, Entity target, double amount) {
        target.getComponent(HealthComponent.class)
            .filter(health -> !health.isDead() && !TimeStop.stopped(target)
                && !target.hasComponent(UnhealableComponent.class))
            .ifPresent(health -> {
                double before = health.current();
                health.set(before + amount);
                double healed = health.current() - before;
                if (!(healed > 0)) return;
                target.getOrAdd(HealsTakenComponent.class, HealsTakenComponent::new).amount += healed;
                Credit.ownerOf(healer).ifPresent(owner -> record.healed(owner, healed));
            });
    }
}
