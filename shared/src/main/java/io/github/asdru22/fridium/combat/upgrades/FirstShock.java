package io.github.asdru22.fridium.combat.upgrades;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.components.ability.WireComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.abilities.WireUpgrade;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.Map;

/**
 * The first hit each foe takes of a wire deals {@code times} as much damage.
 */
public record FirstShock(double times) implements WireUpgrade {
    @Override
    public Hit striking(WireComponent wire, Entity foe, Hit hit) {
        return wire.hurt.contains(foe) ? hit : hit.scaled(times);
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("times", times);
    }
}
