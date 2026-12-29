package io.github.asdru22.fridium.combat.upgrades;

import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.DescriptionArgs;
import io.github.asdru22.fridium.content.abilities.BeamUpgrade;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.Map;

/**
 * Foes hit by a Light Beam are {@link Effects#HINDERED} for {@code seconds}.
 */
public record BlindingLight(float seconds) implements BeamUpgrade {
    @Override
    public void struck(Entity self, Entity foe) {
        foe.getComponent(EffectsComponent.class).ifPresent(fx -> foe.getComponent(StatsComponent.class)
            .ifPresent(stats -> fx.apply(stats, Effects.HINDERED, seconds)));
    }

    /**
     * How much {@code slower} they walk, in percent, and for how many {@code seconds}.
     */
    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("slower", -DescriptionArgs.of(Effects.HINDERED.stats()).args(stats).get("move_speed"),
            "seconds", (double) seconds);
    }
}
