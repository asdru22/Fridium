package io.github.asdru22.fridium.combat.perks;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.DescriptionArgs;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.Map;

/**
 * Gives its holder {@link Effects#GETAWAY}, {@code power} times as strong as defined, for {@link #SECONDS} after each
 * hit it takes. Worn on several items, the strongest counts, as an effect never stacks.
 */
public record Getaway(float power) implements Perk {
    private static final float SECONDS = 2;

    @Override
    public void onHurt(HitResolver hits, Entity self, Entity attacker, Hit landed) {
        self.getComponent(EffectsComponent.class).ifPresent(effects -> self.getComponent(StatsComponent.class)
            .ifPresent(stats -> effects.apply(stats, Effects.GETAWAY, SECONDS, power)));
    }

    /**
     * The effect's own numbers at this power, and {@code seconds}.
     */
    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return DescriptionArgs.of(Effects.GETAWAY.stats(power))
            .and(DescriptionArgs.of("seconds", SECONDS)).args(stats);
    }
}
