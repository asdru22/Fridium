package io.github.asdru22.fridium.combat.perks;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.Map;

/**
 * Heals its holder by {@code amount} on each kill by a hit of its own, whether of its weapon, an ability or an artefact:
 * not by its pets and totems.
 */
public record Devour(double amount) implements Perk {
    @Override
    public void onKill(HitResolver hits, Entity self, Entity victim, Hit killing, double excess) {
        hits.healing().heal(self, self, amount);
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("heal", amount);
    }
}
