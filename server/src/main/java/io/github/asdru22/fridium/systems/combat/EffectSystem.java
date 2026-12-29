package io.github.asdru22.fridium.systems.combat;

import io.github.asdru22.fridium.combat.TimeStop;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

/**
 * Server side: counts down every {@link EffectsComponent} and takes an effect's stat changes away when it ends.
 * Those of an entity whose time stands still ({@link TimeStop}) do not.
 */
public final class EffectSystem implements GameSystem {
    @Override
    public void update(World world, float delta) {
        world.eachEntity(EffectsComponent.class, StatsComponent.class,
            (e, fx, stats) -> fx.tick(stats, TimeStop.delta(e, delta)));
    }
}
