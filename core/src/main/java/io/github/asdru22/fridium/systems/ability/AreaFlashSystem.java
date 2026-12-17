package io.github.asdru22.fridium.systems.ability;

import io.github.asdru22.fridium.components.ability.AreaFlashComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

/**
 * Server side: counts down every {@link AreaFlashComponent} and despawns it when its time is up.
 */
public final class AreaFlashSystem implements GameSystem {
    @Override
    public void update(World world, float delta) {
        world.eachEntity(AreaFlashComponent.class, (e, flash) -> {
            flash.left -= delta;
            if (flash.left <= 0) world.despawn(e);
        });
    }
}
