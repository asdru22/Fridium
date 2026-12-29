package io.github.asdru22.fridium.systems.ability;

import io.github.asdru22.fridium.components.ability.BeamComponent;
import io.github.asdru22.fridium.components.ability.ChargeComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.abilities.BeamUpgrade;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

/**
 * Server side: keeps whoever holds a {@link ChargeComponent charge} or a {@link BeamComponent beam} of light
 * {@link Effects#CHARGING}, as strongly as its {@link BeamUpgrade}s say, and ends that with it. Ended here and not by its
 * time alone, as effects do not count down in the lobby, and go through doors while the charge does not. Add it after
 * {@link BeamSystem}.
 */
public final class HeldLightSystem implements GameSystem {
    /**
     * Seconds the effect is given for each time: any longer than a tick.
     */
    private static final float SECONDS = 0.25f;

    @Override
    public void update(World world, float delta) {
        world.eachEntity(EffectsComponent.class, StatsComponent.class, (e, effects, stats) -> {
            if (e.hasComponent(ChargeComponent.class) || e.hasComponent(BeamComponent.class))
                effects.apply(stats, Effects.CHARGING, SECONDS, power(e));
            else effects.end(stats, Effects.CHARGING);
        });
    }

    private static float power(Entity hero) {
        float power = 1;
        for (var upgrade : BeamUpgrade.of(hero)) power = upgrade.slowed(hero, power);
        return power;
    }
}
