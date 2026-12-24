package io.github.asdru22.fridium.combat.upgrades;

import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.DescriptionArgs;
import io.github.asdru22.fridium.content.abilities.JudgementAbility;
import io.github.asdru22.fridium.content.abilities.JudgementUpgrade;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.Map;

/**
 * The marked foe deals less damage: it has {@link Effects#SHAKEN} for as long as the mark.
 */
public record ShakenFaith() implements JudgementUpgrade {
    @Override
    public void marked(Entity caster, Entity foe) {
        foe.getComponent(EffectsComponent.class).ifPresent(fx -> foe.getComponent(StatsComponent.class)
            .ifPresent(stats -> fx.apply(stats, Effects.SHAKEN, JudgementAbility.SECONDS)));
    }

    @Override
    public void unmarked(Entity caster, Entity foe) {
        foe.getComponent(EffectsComponent.class).ifPresent(fx -> foe.getComponent(StatsComponent.class)
            .ifPresent(stats -> fx.end(stats, Effects.SHAKEN)));
    }

    /**
     * How much {@code less} damage the foe deals, in percent.
     */
    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("less", -DescriptionArgs.of(Effects.SHAKEN.stats()).args(stats).get("damage"));
    }
}
