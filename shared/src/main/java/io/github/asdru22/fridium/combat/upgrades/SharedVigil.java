package io.github.asdru22.fridium.combat.upgrades;

import io.github.asdru22.fridium.ai.Targeting;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.abilities.BraceUpgrade;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.ReachShape;
import io.github.asdru22.fridium.stats.Stat;

import java.util.Map;

/**
 * While its hero is braced, allies within {@code reach}, but not the hero, have {@link Effects#VIGIL}. Totems
 * have no effects, so they get nothing.
 */
public record SharedVigil(ReachShape reach) implements BraceUpgrade {
    /**
     * Seconds the effect lasts after the last tick an ally was near.
     */
    private static final float LINGER = 0.25f;

    @Override
    public void tick(World world, Entity self, float delta) {
        self.getComponent(TransformComponent.class).ifPresent(t -> {
            var targets = new Targeting();
            targets.refresh(world);
            targets.eachAlly(self, HitboxComponent.middle(self, t.pos), reach, ally -> {
                if (ally == self) return;
                ally.getComponent(EffectsComponent.class).ifPresent(fx -> ally.getComponent(StatsComponent.class)
                    .ifPresent(stats -> fx.apply(stats, Effects.VIGIL, LINGER)));
            });
        });
    }

    /**
     * The {@code radius}, and the {@code less} damage allies take, in percent.
     */
    @Override
    public Map<String, Double> args(StatsComponent stats) {
        double taken = Effects.VIGIL.bonuses().stream().filter(b -> b.stat() == Stat.DAMAGE_TAKEN)
            .mapToDouble(b -> b.value()).sum();
        return Map.of("radius", (double) reach.width(), "less", -taken);
    }
}
