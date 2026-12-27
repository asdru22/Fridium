package io.github.asdru22.fridium.combat.perks;

import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.combat.TimeStop;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.Map;

/**
 * Each melee attack of its holder that lands on at least one foe makes the next come sooner: {@link Effects#WHIRLING},
 * whose power counts them, up to {@code most}. An attack that lands on nobody ends it, one that everybody dodged or
 * blocked too, and so do {@link #SECONDS} without an attack. Nothing builds up while time stands still
 * ({@link TimeStop}), or a hero could leave the lobby with it.
 */
public record Momentum(int most) implements Perk {
    private static final float SECONDS = 2;
    /**
     * Percent of attack speed each attack that lands adds.
     */
    public static final double FASTER = 12;

    @Override
    public void onSwing(HitResolver hits, Entity self, int landed) {
        if (TimeStop.stopped(self)) return;
        self.getComponent(EffectsComponent.class).ifPresent(effects -> self.getComponent(StatsComponent.class)
            .ifPresent(stats -> count(effects, stats, landed)));
        // The wait after this very attack is already the changed one.
        Combat.clock(self).ifPresent(clock -> Combat.cooldown(self).ifPresent(clock::changeWait));
    }

    private void count(EffectsComponent effects, StatsComponent stats, int landed) {
        if (landed > 0)
            effects.apply(stats, Effects.WHIRLING, SECONDS, Math.min(most, effects.power(Effects.WHIRLING) + 1));
        else effects.end(stats, Effects.WHIRLING);
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("faster", FASTER, "most", FASTER * most, "seconds", (double) SECONDS);
    }
}
