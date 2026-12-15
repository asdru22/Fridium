package io.github.asdru22.fridium.combat.totems;

import io.github.asdru22.fridium.combat.Healing;
import io.github.asdru22.fridium.combat.TotemAction;

/**
 * Heals every living ally of the totem within its radius by {@code amount} health, up to their maximum. Foes are left
 * alone.
 */
public record HealAllies(double amount) implements TotemAction {
    @Override
    public void act(Pulse pulse) {
        pulse.targets().eachAlly(pulse.totem(), pulse.at(), pulse.radius(), ally -> Healing.heal(ally, amount));
    }
}
