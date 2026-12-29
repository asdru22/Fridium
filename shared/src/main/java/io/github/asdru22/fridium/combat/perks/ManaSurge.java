package io.github.asdru22.fridium.combat.perks;

import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.components.ability.ManaComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.stats.Stat;

import java.util.Map;

/**
 * Each attack of its holder takes {@code share} percent of the mana it has left, at least the weapon's
 * {@link Stat#ATTACK_MANA_COST}, and deals {@code more} percent more damage for each mana it took. So an attack is never
 * free, one with little mana left is weak, and with less than the least it is refused like any other staff's.
 */
public record ManaSurge(double share, double more) implements Perk {
    @Override
    public double attackMana(Entity self, double cost) {
        double left = self.getComponent(ManaComponent.class).map(ManaComponent::current).orElse(0.0);
        return Math.max(cost, left * share / 100);
    }

    @Override
    public double onAttack(HitResolver hits, Entity self, double mana) {
        return 1 + mana * more / 100;
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("share", share, "more", more);
    }
}
