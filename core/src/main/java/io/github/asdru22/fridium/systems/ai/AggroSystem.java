package io.github.asdru22.fridium.systems.ai;

import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.components.ai.AggroComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

/**
 * Server side: counts down each mob's {@link AggroComponent} and calms it when the time is up or its target died,
 * left the match or has no body. Add it before {@link ChaseSystem}, which reads the target.
 */
public final class AggroSystem implements GameSystem {
    @Override
    public void update(World world, float delta) {
        world.each(AggroComponent.class, aggro -> {
            if (aggro.target == null) return;
            aggro.left -= delta;
            var target = aggro.target;
            if (aggro.left <= 0 || !world.contains(target) || !Combat.alive(target)
                || !target.hasComponent(TransformComponent.class)) aggro.calm();
        });
    }
}
