package io.github.asdru22.fridium.systems.ability;

import io.github.asdru22.fridium.components.ability.CooldownsComponent;
import io.github.asdru22.fridium.components.ability.TimeStoppedComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

/**
 * Server side: counts down every {@link CooldownsComponent}, so abilities and artefacts never count time themselves;
 * those of an entity with {@link TimeStoppedComponent} stand still.
 * Add it before {@link io.github.asdru22.fridium.systems.input.PlayerInputSystem} and {@link ArtefactSystem}, which
 * read and start the cooldowns.
 */
public final class CooldownSystem implements GameSystem {
    @Override
    public void update(World world, float delta) {
        world.eachEntity(CooldownsComponent.class, (e, c) -> {
            if (!e.hasComponent(TimeStoppedComponent.class)) c.cooldowns.tick(delta);
        });
    }
}
