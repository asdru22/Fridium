package io.github.asdru22.fridium.combat.upgrades;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.abilities.BeamUpgrade;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.Map;

/**
 * What is shot from a charge ignores {@code share} (0.5 for half) of a foe's defense, whether a bolt or a beam.
 */
public record BurnThrough(double share) implements BeamUpgrade {
    @Override
    public Hit charged(Entity self, Hit hit) {
        return hit.ignoring(share);
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("ignored", share * 100);
    }
}
