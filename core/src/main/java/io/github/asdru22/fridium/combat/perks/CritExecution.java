package io.github.asdru22.fridium.combat.perks;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.components.combat.BossComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.combat.UnkillableComponent;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.Map;

/**
 * A critical hit of its holder on a foe with less than {@code below} percent of its health left before the hit kills it,
 * whatever its defense or shield: the hit takes all the health there is and no more, so nothing is left over for what asks
 * for the excess of a kill. A boss takes {@code percent} percent more damage from it instead, and nothing happens to what
 * cannot die. Held through {@link WeaponHits}, so no hit of an ability does this, crit or not.
 */
public record CritExecution(double below, double percent) implements Perk {
    @Override
    public Hit dealing(Entity self, Entity target, Hit hit) {
        var health = target.getComponent(HealthComponent.class);
        if (!hit.crit() || health.isEmpty() || health.get().current() >= health.get().max() * below / 100) return hit;
        if (target.hasComponent(UnkillableComponent.class)) return hit;
        if (target.hasComponent(BossComponent.class)) return hit.scaled(1 + percent / 100);
        return hit.withAmount(Math.max(hit.amount(), health.get().current()));
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("below", below, "more", percent);
    }
}
