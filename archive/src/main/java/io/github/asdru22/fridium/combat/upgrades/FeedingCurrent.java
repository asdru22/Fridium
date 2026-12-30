package io.github.asdru22.fridium.combat.upgrades;

import io.github.asdru22.fridium.components.ability.WireComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.abilities.WireUpgrade;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.Map;

/**
 * Each foe that dies in an Electric Field makes it stay {@code longer} seconds longer, up to {@code most} in all.
 */
public record FeedingCurrent(float longer, float most) implements WireUpgrade {
    @Override
    public void died(WireComponent wire, Entity foe) {
        if (wire.closed) wire.extend(longer, most);
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("longer", (double) longer, "most", (double) most);
    }
}
