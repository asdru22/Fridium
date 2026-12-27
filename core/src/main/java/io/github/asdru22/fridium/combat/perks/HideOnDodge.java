package io.github.asdru22.fridium.combat.perks;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.components.ai.HiddenComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.Map;

/**
 * Dodging a hit makes its holder {@link Effects#INVISIBLE} for {@code seconds}, and every mob angry with it forgets it, but
 * for those it taunted ({@link io.github.asdru22.fridium.combat.effects.Hide}): each dodge does, also while still
 * invisible. One that is so for longer already, as by an artefact, keeps its time.
 */
public record HideOnDodge(float seconds) implements Perk {
    @Override
    public void onDodge(HitResolver hits, Entity self, Entity attacker, Hit dodged) {
        self.getComponent(EffectsComponent.class).ifPresent(effects -> self.getComponent(StatsComponent.class).ifPresent(stats -> {
            if (effects.has(Effects.INVISIBLE)) effects.prolong(Effects.INVISIBLE, seconds);
            else effects.apply(stats, Effects.INVISIBLE, seconds);
            self.getOrAdd(HiddenComponent.class, HiddenComponent::new).dodged = true;
        }));
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("seconds", (double) seconds);
    }
}
