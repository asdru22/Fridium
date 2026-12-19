package io.github.asdru22.fridium.content;

import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.stats.Stat;

import java.util.Map;

/**
 * The stats a creature (hero, enemy, pet) spawns with, before items, skills and effects; stats it does not name start
 * at 0.
 *
 * @param values each named stat's base value; read-only
 */
public record BaseStats(Map<Stat, Double> values) {
    public BaseStats {
        values = Map.copyOf(values);
    }

    /**
     * The base value of {@code stat}, or null if it is not named.
     */
    public Double get(Stat stat) {
        return values.get(stat);
    }

    /**
     * A fresh {@link StatsComponent} with these values: stats belong to one creature, so each spawn gets its own.
     */
    public StatsComponent newStats() {
        var result = new StatsComponent();
        values.forEach(result::with);
        return result;
    }
}
