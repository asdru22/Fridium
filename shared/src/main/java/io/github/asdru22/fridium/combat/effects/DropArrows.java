package io.github.asdru22.fridium.combat.effects;

import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.EffectRule;
import io.github.asdru22.fridium.combat.perks.RainOnShot;
import io.github.asdru22.fridium.components.combat.PerksComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.abilities.RainUpgrade;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

import java.util.List;
import java.util.Map;

/**
 * Whoever has the effect drops arrows where its shots stop, as {@code rain} says. Its {@link RainUpgrade}s hear when the
 * effect is over, unless it ended with its hero's death.
 */
public record DropArrows(RainOnShot rain) implements EffectRule {
    @Override
    public void start(World world, Entity e) {
        e.getOrAdd(PerksComponent.class, () -> new PerksComponent(List.of())).add(DropArrows.class, rain);
    }

    @Override
    public void end(World world, Entity e) {
        e.getComponent(PerksComponent.class).ifPresent(perks -> perks.remove(DropArrows.class));
        if (Combat.alive(e)) for (var upgrade : RainUpgrade.of(e)) upgrade.ended(world, e);
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return rain.args(stats);
    }
}
