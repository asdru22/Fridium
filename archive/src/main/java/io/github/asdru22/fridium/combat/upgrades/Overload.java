package io.github.asdru22.fridium.combat.upgrades;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.components.ability.WireComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.abilities.WireUpgrade;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.Map;

/**
 * An Electric Field hurts more the further it has closed in: by the share {@code more} at its smallest (0.5 for 50%).
 */
public record Overload(double more) implements WireUpgrade {
    @Override
    public Hit striking(WireComponent wire, Entity foe, Hit hit) {
        return hit.scaled(1 + more * wire.closedIn);
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("more", more * 100);
    }
}
