package io.github.asdru22.fridium.combat.perks;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.Map;

/**
 * Heals its holder by {@code amount} health on each hit it lands, up to its maximum. A dead holder, such as an archer
 * whose arrow lands after it fell, stays dead.
 */
public record HealOnHit(double amount) implements Perk {
    @Override
    public void onHit(HitResolver hits, Entity self, Entity target, Hit landed) {
        hits.healing().heal(self, self, amount);
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("heal", amount);
    }
}
