package io.github.asdru22.fridium.combat.totems;

import io.github.asdru22.fridium.combat.TotemAction;
import io.github.asdru22.fridium.components.combat.HealthComponent;

/**
 * Heals every living ally of the totem within its radius by {@code amount} health, up to their maximum. Foes are left
 * alone.
 */
public record HealAllies(double amount) implements TotemAction {
    @Override
    public void act(Pulse pulse) {
        pulse.targets().eachAlly(pulse.totem(), pulse.at(), pulse.radius(), ally ->
            ally.getComponent(HealthComponent.class).ifPresent(h -> h.set(h.current() + amount)));
    }
}
