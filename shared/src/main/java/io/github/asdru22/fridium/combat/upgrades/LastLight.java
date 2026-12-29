package io.github.asdru22.fridium.combat.upgrades;

import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.abilities.TotemUpgrade;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.Map;

/**
 * The totem heals allies below {@code share} of their max health (0.4 for 40%) {@code factor} times as much.
 */
public record LastLight(double share, double factor) implements TotemUpgrade {
    @Override
    public double healing(Entity ally, double amount) {
        boolean low = ally.getComponent(HealthComponent.class).filter(h -> h.current() < h.max() * share).isPresent();
        return low ? amount * factor : amount;
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("below", share * 100, "factor", factor);
    }
}
