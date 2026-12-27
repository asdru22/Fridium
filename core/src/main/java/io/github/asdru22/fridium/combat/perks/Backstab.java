package io.github.asdru22.fridium.combat.perks;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.Map;

/**
 * Its holder's hits deal {@code percent} percent more damage to whoever has its back to it: the holder stands in the
 * half circle the target does not face.
 */
public record Backstab(double percent) implements Perk {
    @Override
    public Hit outgoing(Entity self, Entity target, Hit hit) {
        return HitArc.fromBehind(target, Between.floor(self, target)) ? hit.scaled(1 + percent / 100) : hit;
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("more", percent);
    }
}
