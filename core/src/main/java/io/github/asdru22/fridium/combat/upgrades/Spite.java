package io.github.asdru22.fridium.combat.upgrades;

import io.github.asdru22.fridium.combat.perks.Thorns;
import io.github.asdru22.fridium.components.ability.TotemComponent;
import io.github.asdru22.fridium.components.combat.PerksComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.abilities.TotemUpgrade;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.stats.Strength;

import java.util.List;
import java.util.Map;

/**
 * The totem hurts back whoever hits it, as {@code thorns} do, grown by the level its owner's weapon had when it was
 * planted.
 */
public record Spite(Thorns thorns) implements TotemUpgrade {
    @Override
    public void planted(Entity totem) {
        var strength = totem.getComponent(TotemComponent.class).map(planted -> planted.strength).orElse(Strength.NONE);
        totem.getOrAdd(PerksComponent.class, () -> new PerksComponent(List.of())).add(Spite.class, thorns.grown(strength));
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return thorns.grown(stats.strength()).args(stats);
    }
}
