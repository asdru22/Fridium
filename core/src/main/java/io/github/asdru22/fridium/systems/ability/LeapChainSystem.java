package io.github.asdru22.fridium.systems.ability;

import io.github.asdru22.fridium.combat.TimeStop;
import io.github.asdru22.fridium.components.ability.DashComponent;
import io.github.asdru22.fridium.components.ability.LeapChainComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

/**
 * Server side: counts down the time a hero has to use its free leaps ({@link LeapChainComponent}), not while it is in
 * the middle of one or its time stands still. Add it after {@link DashSystem}, where leaps land.
 */
public final class LeapChainSystem implements GameSystem {
    @Override
    public void update(World world, float delta) {
        world.eachEntity(LeapChainComponent.class, (hero, chain) -> {
            if (!hero.hasComponent(DashComponent.class)) chain.tick(TimeStop.delta(hero, delta));
        });
    }
}
