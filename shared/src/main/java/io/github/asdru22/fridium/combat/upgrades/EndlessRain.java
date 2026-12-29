package io.github.asdru22.fridium.combat.upgrades;

import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.abilities.Abilities;
import io.github.asdru22.fridium.content.abilities.RainUpgrade;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

import java.util.Map;

/**
 * Each burst of arrows makes a running Rain Shots last {@code longer} seconds longer, up to {@code most} per cast.
 */
public record EndlessRain(float longer, float most) implements RainUpgrade {
    @Override
    public void burst(World world, HitResolver hits, Entity self, Entity foe) {
        self.getComponent(EffectsComponent.class).ifPresent(fx -> self.getComponent(StatsComponent.class).ifPresent(
            stats -> fx.extend(Effects.RAIN_SHOTS, longer, Abilities.RAIN_SHOTS.seconds(stats) + most)));
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("longer", (double) longer, "most", (double) most);
    }
}
