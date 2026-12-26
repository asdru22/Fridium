package io.github.asdru22.fridium.combat.perks;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.Map;

/**
 * Its holder's hits, abilities included, deal {@code percent} percent more damage to whoever is at full health. Of an
 * attack that strikes several times, only the first strike finds it so.
 */
public record Ambush(double percent) implements Perk {
    @Override
    public Hit outgoing(Entity self, Entity target, Hit hit) {
        boolean unhurt = target.getComponent(HealthComponent.class).filter(h -> h.current() >= h.max()).isPresent();
        return unhurt ? hit.scaled(1 + percent / 100) : hit;
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("more", percent);
    }
}
