package io.github.asdru22.fridium.systems.ai;

import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.components.ai.AggroComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

/**
 * Server side: counts down each mob's {@link AggroComponent} and calms it when the time is up or its target died,
 * left the match or has no body. A taunted mob that calms early, its taunter gone, loses its
 * {@link Effects#TAUNTED} icon with it. Add it before {@link ChaseSystem}, which reads the target.
 */
public final class AggroSystem implements GameSystem {
    @Override
    public void update(World world, float delta) {
        world.eachEntity(AggroComponent.class, (e, aggro) -> {
            if (aggro.target == null) return;
            aggro.left -= delta;
            var target = aggro.target;
            if (aggro.left > 0 && world.contains(target) && Combat.alive(target)
                && target.hasComponent(TransformComponent.class)) return;
            if (aggro.taunted) e.getComponent(EffectsComponent.class).ifPresent(fx ->
                e.getComponent(StatsComponent.class).ifPresent(stats -> fx.end(stats, Effects.TAUNTED)));
            aggro.calm();
        });
    }
}
