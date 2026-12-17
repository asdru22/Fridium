package io.github.asdru22.fridium.systems.combat;

import io.github.asdru22.fridium.components.ability.TimeStoppedComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

/**
 * Server side: counts down every {@link EffectsComponent} and takes an effect's stat changes away when it ends.
 * Those of an entity with {@link TimeStoppedComponent} stand still.
 */
public final class EffectSystem implements GameSystem {
    @Override
    public void update(World world, float delta) {
        world.eachEntity(EffectsComponent.class, StatsComponent.class, (e, fx, stats) -> {
            if (!e.hasComponent(TimeStoppedComponent.class)) fx.tick(stats, delta);
        });
    }
}
