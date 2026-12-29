package io.github.asdru22.fridium.combat.totems;

import io.github.asdru22.fridium.combat.TotemAction;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.DescriptionArgs;
import io.github.asdru22.fridium.content.effects.EffectDef;
import io.github.asdru22.fridium.content.totems.TotemBoost;

import java.util.Map;

/**
 * Gives every foe of the totem within its radius {@code effect} for {@code seconds}, renewed each period, as
 * {@link ShieldAllies} does to allies: so {@code seconds} should be a little longer than the totem's period. The effect is
 * as strong as the totem. Its description names the effect's stat changes ({@code {damage_taken}}).
 */
public record WeakenFoes(EffectDef effect, float seconds) implements TotemAction {
    public WeakenFoes {
        if (seconds <= 0) throw new IllegalArgumentException("seconds must be positive");
    }

    @Override
    public void act(Pulse pulse) {
        pulse.targets().eachHostile(pulse.totem(), pulse.at(), pulse.radius(), foe ->
            foe.getComponent(EffectsComponent.class).ifPresent(fx -> foe.getComponent(StatsComponent.class)
                .ifPresent(stats -> fx.apply(stats, effect, seconds, pulse.power()))));
    }

    @Override
    public Map<String, Double> args(StatsComponent stats, TotemBoost boost) {
        return DescriptionArgs.of(effect.stats(boost.power())).args(stats);
    }
}
