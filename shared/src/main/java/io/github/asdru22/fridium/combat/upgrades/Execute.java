package io.github.asdru22.fridium.combat.upgrades;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.components.ability.JudgementComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.abilities.DashUpgrade;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.Map;

/**
 * The dash deals {@code factor} times its damage to the foe its hero has marked with Judgement.
 */
public record Execute(double factor) implements DashUpgrade {
    @Override
    public Hit striking(Entity self, Entity target, Hit hit) {
        boolean marked = self.getComponent(JudgementComponent.class).map(j -> j.marked == target).orElse(false);
        return marked ? hit.scaled(factor) : hit;
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("factor", factor);
    }
}
