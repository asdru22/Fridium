package io.github.asdru22.fridium.combat.upgrades;

import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.DescriptionArgs;
import io.github.asdru22.fridium.content.abilities.DashUpgrade;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

import java.util.Map;

/**
 * After a leap its hero, and the ally it leapt to if any, have {@link Effects#BODYGUARD} for {@code seconds}. Totems
 * have no effects, so one leapt to gets nothing.
 */
public record Bodyguard(float seconds) implements DashUpgrade {
    @Override
    public void landed(World world, Entity self, Entity reached, int kills) {
        embolden(self);
        if (reached != null && Combat.alive(reached) && HitResolver.allied(self, reached)) embolden(reached);
    }

    private void embolden(Entity e) {
        e.getComponent(EffectsComponent.class).ifPresent(fx -> e.getComponent(StatsComponent.class)
            .ifPresent(stats -> fx.apply(stats, Effects.BODYGUARD, seconds)));
    }

    @Override
    public void forgotten(Entity self) {
        EffectsComponent.end(self, Effects.BODYGUARD);
    }

    /**
     * How much {@code more} damage they deal, in percent, and for how many {@code seconds}.
     */
    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("more", DescriptionArgs.of(Effects.BODYGUARD.stats()).args(stats).get("damage"),
            "seconds", (double) seconds);
    }
}
