package io.github.asdru22.fridium.combat.perks;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.Map;

/**
 * Its holder's hits, abilities included, deal {@code percent} percent more damage to whoever has less than
 * {@link #BELOW} percent of its health left.
 */
public record Finisher(double percent) implements Perk {
    private static final double BELOW = 35;

    @Override
    public Hit outgoing(Entity self, Entity target, Hit hit) {
        boolean weak = target.getComponent(HealthComponent.class)
            .filter(h -> h.current() < h.max() * BELOW / 100).isPresent();
        return weak ? hit.scaled(1 + percent / 100) : hit;
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("more", percent, "below", BELOW);
    }
}
