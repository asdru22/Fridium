package io.github.asdru22.fridium.combat.upgrades;

import io.github.asdru22.fridium.combat.perks.Thorns;
import io.github.asdru22.fridium.components.combat.PerksComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.abilities.TotemUpgrade;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.List;
import java.util.Map;

/**
 * The totem hurts back whoever hits it, as {@code thorns} do.
 */
public record Spite(Thorns thorns) implements TotemUpgrade {
    @Override
    public void planted(Entity totem) {
        totem.getOrAdd(PerksComponent.class, () -> new PerksComponent(List.of())).add(Spite.class, thorns);
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return thorns.args(stats);
    }
}
