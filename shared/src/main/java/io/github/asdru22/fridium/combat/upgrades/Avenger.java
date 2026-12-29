package io.github.asdru22.fridium.combat.upgrades;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.components.combat.AggressorComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.abilities.DashUpgrade;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.Map;

/**
 * The dash deals {@code more} (0.5 for half as much again) to foes that hurt a hero, pet or totem in the last
 * {@code seconds}.
 */
public record Avenger(double more, float seconds) implements DashUpgrade {
    @Override
    public Hit striking(Entity self, Entity target, Hit hit) {
        boolean guilty = target.getComponent(AggressorComponent.class).map(a -> a.ago <= seconds).orElse(false);
        return guilty ? hit.scaled(1 + more) : hit;
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("more", more * 100, "seconds", (double) seconds);
    }
}
