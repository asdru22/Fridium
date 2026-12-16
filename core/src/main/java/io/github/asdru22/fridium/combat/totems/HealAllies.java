package io.github.asdru22.fridium.combat.totems;

import io.github.asdru22.fridium.combat.TotemAction;
import io.github.asdru22.fridium.components.combat.StatsComponent;

import java.util.Map;

/**
 * Heals every living ally of the totem within its radius by {@code amount} health, up to their maximum. Foes are left
 * alone.
 */
public record HealAllies(double amount) implements TotemAction {
    @Override
    public void act(Pulse pulse) {
        pulse.targets().eachAlly(pulse.totem(), pulse.at(), pulse.radius(),
            ally -> pulse.hits().healing().heal(pulse.totem(), ally, amount));
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("heal", amount);
    }
}
