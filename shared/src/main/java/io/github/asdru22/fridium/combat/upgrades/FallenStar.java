package io.github.asdru22.fridium.combat.upgrades;

import io.github.asdru22.fridium.combat.DashBlow;
import io.github.asdru22.fridium.components.ability.LeapChainComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.abilities.DashUpgrade;
import io.github.asdru22.fridium.content.abilities.LeapAbility;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

import java.util.Map;

/**
 * A leap lands as {@code impact}, and a landing that kills gives a free leap for {@code seconds}, once per leap paid for
 * however many die.
 */
public record FallenStar(LeapAbility.Impact impact, float seconds) implements DashUpgrade {
    @Override
    public LeapAbility.Impact landing(LeapAbility.Impact before) {
        return impact;
    }

    @Override
    public void landed(World world, Entity self, Entity reached, int kills) {
        if (kills > 0)
            self.getOrAdd(LeapChainComponent.class, LeapChainComponent::new).give(FallenStar.class, seconds);
    }

    /**
     * What a landing deals with {@code stats}, its {@code radius}, and the {@code seconds} the free leap lasts.
     */
    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("damage", DashBlow.damage(stats, impact.damage()), "radius", (double) impact.reach().width(),
            "seconds", (double) seconds);
    }
}
