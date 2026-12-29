package io.github.asdru22.fridium.combat.upgrades;

import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.DescriptionArgs;
import io.github.asdru22.fridium.content.abilities.BeamUpgrade;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.Map;

/**
 * Charging or holding a beam slows by only {@code share} (0.5 for half) of what it would.
 */
public record SureFooting(float share) implements BeamUpgrade {
    @Override
    public float slowed(Entity self, float power) {
        return power * share;
    }

    /**
     * How much {@code slower} it still walks, in percent.
     */
    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("slower",
            -DescriptionArgs.of(Effects.CHARGING.stats(share)).args(stats).get("move_speed"));
    }
}
