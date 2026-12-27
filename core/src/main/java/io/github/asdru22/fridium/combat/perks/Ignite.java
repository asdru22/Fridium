package io.github.asdru22.fridium.combat.perks;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.components.combat.BurningComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.Map;

/**
 * Each hit its holder lands sets the target alight: it burns for {@code total} damage in all over
 * {@link BurningComponent#SECONDS}, and starts over when hit again. Whoever dodged or blocked the hit does not burn.
 */
public record Ignite(double total) implements Perk {
    @Override
    public void onHit(HitResolver hits, Entity self, Entity target, Hit landed) {
        target.getOrAdd(BurningComponent.class, BurningComponent::new).light(self, total, landed.hitKind());
        target.getComponent(EffectsComponent.class).ifPresent(effects -> target.getComponent(StatsComponent.class)
            .ifPresent(stats -> effects.apply(stats, Effects.BURNING, BurningComponent.SECONDS)));
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("burn", total, "seconds", (double) BurningComponent.SECONDS);
    }
}
