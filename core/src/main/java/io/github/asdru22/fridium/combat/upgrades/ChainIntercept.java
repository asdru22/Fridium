package io.github.asdru22.fridium.combat.upgrades;

import io.github.asdru22.fridium.components.ability.LeapChainComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.abilities.DashUpgrade;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

import java.util.Map;

/**
 * Landing from a leap gives a free one for {@code seconds}, once per leap paid for.
 */
public record ChainIntercept(float seconds) implements DashUpgrade {
    @Override
    public void landed(World world, Entity self, Entity reached, int kills) {
        self.getOrAdd(LeapChainComponent.class, LeapChainComponent::new).give(ChainIntercept.class, seconds);
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("seconds", (double) seconds);
    }
}
