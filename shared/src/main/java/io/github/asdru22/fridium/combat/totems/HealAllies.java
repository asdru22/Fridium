package io.github.asdru22.fridium.combat.totems;

import io.github.asdru22.fridium.combat.TotemAction;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.abilities.TotemUpgrade;
import io.github.asdru22.fridium.content.totems.TotemBoost;

import java.util.Map;

/**
 * Heals every living ally of the totem within its radius by {@code amount} health, times the totem's
 * {@link Pulse#power} and what the level of the item it comes from makes of it ({@link Pulse#strength}), up to their
 * maximum. The totem's {@link TotemUpgrade}s may change how much each gets, and hear what was too much. Foes are left
 * alone.
 */
public record HealAllies(double amount) implements TotemAction {
    @Override
    public void act(Pulse pulse) {
        pulse.targets().eachAlly(pulse.totem(), pulse.at(), pulse.radius(), ally -> {
            double heal = amount * pulse.power() * pulse.strength().heal();
            for (var upgrade : pulse.upgrades()) heal = upgrade.healing(ally, heal);
            double over = pulse.hits().healing().heal(pulse.totem(), ally, heal);
            if (over > 0) for (var upgrade : pulse.upgrades()) upgrade.overhealed(ally, over);
        });
    }

    @Override
    public Map<String, Double> args(StatsComponent stats, TotemBoost boost) {
        return Map.of("heal", amount * boost.power() * boost.strength().heal());
    }
}
