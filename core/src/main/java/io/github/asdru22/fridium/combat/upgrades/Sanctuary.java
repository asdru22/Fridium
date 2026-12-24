package io.github.asdru22.fridium.combat.upgrades;

import io.github.asdru22.fridium.combat.TotemAction;
import io.github.asdru22.fridium.combat.totems.ShieldAllies;
import io.github.asdru22.fridium.components.ability.SanctuaryComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.abilities.TotemUpgrade;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.stats.Stat;

import java.util.Map;

/**
 * The totem also does what {@code shield} does each time it acts, and once in its life keeps a hero inside who would
 * die at 1 health ({@link SanctuaryComponent}).
 */
public record Sanctuary(ShieldAllies shield) implements TotemUpgrade {
    @Override
    public void planted(Entity totem) {
        totem.addComponent(SanctuaryComponent.class, new SanctuaryComponent());
    }

    @Override
    public void act(TotemAction.Pulse pulse) {
        shield.act(pulse);
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return shield.args(stats, (float) stats.power(Stat.TOTEM_POWER));
    }
}
