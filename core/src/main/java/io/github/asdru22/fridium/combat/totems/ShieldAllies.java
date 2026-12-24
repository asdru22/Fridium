package io.github.asdru22.fridium.combat.totems;

import io.github.asdru22.fridium.combat.TotemAction;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.DescriptionArgs;
import io.github.asdru22.fridium.content.effects.EffectDef;

import java.util.Map;

/**
 * Gives every living ally of the totem within its radius {@code effect} for {@code seconds}, renewed each period: an
 * ally keeps it while it stays inside and loses it {@code seconds} after leaving, so {@code seconds} should be a little
 * longer than the totem's period. The effect is as strong as the totem ({@link Pulse#power}). Foes are left alone. Its description names the effect's stat changes
 * ({@code {defense}}).
 */
public record ShieldAllies(EffectDef effect, float seconds) implements TotemAction {
    public ShieldAllies {
        if (seconds <= 0) throw new IllegalArgumentException("seconds must be positive");
    }

    @Override
    public void act(Pulse pulse) {
        pulse.targets().eachAlly(pulse.totem(), pulse.at(), pulse.radius(), ally ->
            ally.getComponent(EffectsComponent.class).ifPresent(fx -> ally.getComponent(StatsComponent.class)
                .ifPresent(stats -> fx.apply(stats, effect, seconds, pulse.power()))));
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return args(stats, 1);
    }

    @Override
    public Map<String, Double> args(StatsComponent stats, float power) {
        return DescriptionArgs.of(effect.stats(power)).args(stats);
    }
}
