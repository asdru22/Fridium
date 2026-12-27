package io.github.asdru22.fridium.combat.perks;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.Map;

/**
 * Its holder's hits deal {@code percent} percent more damage to whoever is more than {@link #BEYOND} tiles away.
 */
public record Skewer(double percent) implements Perk {
    /**
     * Tiles on the floor between holder and target.
     */
    private static final double BEYOND = 2;

    @Override
    public Hit outgoing(Entity self, Entity target, Hit hit) {
        return Between.floor(self, target).len() > BEYOND ? hit.scaled(1 + percent / 100) : hit;
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("more", percent, "beyond", BEYOND);
    }
}
