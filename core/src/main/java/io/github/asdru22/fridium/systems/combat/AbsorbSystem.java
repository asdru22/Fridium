package io.github.asdru22.fridium.systems.combat;

import io.github.asdru22.fridium.combat.TimeStop;
import io.github.asdru22.fridium.components.combat.AbsorbComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

/**
 * Server side: counts down every {@link AbsorbComponent} and takes it away when its time is over. That of an entity
 * whose time stands still ({@link TimeStop}) stays.
 */
public final class AbsorbSystem implements GameSystem {
    @Override
    public void update(World world, float delta) {
        world.eachEntity(AbsorbComponent.class, (e, absorb) -> {
            absorb.left -= TimeStop.delta(e, delta);
            if (absorb.left <= 0) e.removeComponent(AbsorbComponent.class);
        });
    }
}
