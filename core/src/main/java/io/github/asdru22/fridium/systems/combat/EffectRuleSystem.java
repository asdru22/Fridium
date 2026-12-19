package io.github.asdru22.fridium.systems.combat;

import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

/**
 * Server side: calls the {@link io.github.asdru22.fridium.combat.EffectRule}s of every effect that started or ended
 * since the last tick ({@link EffectsComponent#drainChanges}), in the order it happened. Add it before the AI, so an
 * effect given last tick counts for whom mobs see this one.
 */
public final class EffectRuleSystem implements GameSystem {
    @Override
    public void update(World world, float delta) {
        world.eachEntity(EffectsComponent.class, (e, fx) -> fx.drainChanges((def, phase) -> {
            for (var rule : def.rules()) phase.fire(rule, world, e);
        }));
    }
}
