package io.github.asdru22.fridium.systems.render.world;

import io.github.asdru22.fridium.components.render.HitFlashComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

/**
 * Client side: fades out {@link HitFlashComponent}s. Add it before {@link RenderSystem}.
 */
public final class HitFlashSystem implements GameSystem {
    @Override
    public void update(World world, float delta) {
        world.each(HitFlashComponent.class, f -> f.tick(delta));
    }
}
