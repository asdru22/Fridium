package io.github.asdru22.fridium.combat.perks;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.Map;

/**
 * Being hurt gives its holder {@link Effects#RIPOSTE} for {@link #SECONDS}: the next hit it lands meanwhile deals
 * {@code percent} percent more damage and ends it. One dodged or blocked does not use it up.
 */
public record Riposte(double percent) implements Perk {
    private static final float SECONDS = 3;

    @Override
    public void onHurt(HitResolver hits, Entity self, Entity attacker, Hit landed) {
        self.getComponent(EffectsComponent.class).ifPresent(effects -> self.getComponent(StatsComponent.class)
            .ifPresent(stats -> effects.apply(stats, Effects.RIPOSTE, SECONDS)));
    }

    @Override
    public Hit outgoing(Entity self, Entity target, Hit hit) {
        boolean ready = self.getComponent(EffectsComponent.class).filter(e -> e.has(Effects.RIPOSTE)).isPresent();
        return ready ? hit.scaled(1 + percent / 100) : hit;
    }

    @Override
    public void onHit(HitResolver hits, Entity self, Entity target, Hit landed) {
        self.getComponent(EffectsComponent.class).ifPresent(effects -> self.getComponent(StatsComponent.class)
            .ifPresent(stats -> effects.end(stats, Effects.RIPOSTE)));
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("more", percent, "seconds", (double) SECONDS);
    }
}
