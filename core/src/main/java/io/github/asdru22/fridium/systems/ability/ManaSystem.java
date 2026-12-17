package io.github.asdru22.fridium.systems.ability;

import io.github.asdru22.fridium.components.ability.ManaComponent;
import io.github.asdru22.fridium.components.ability.TimeStoppedComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.stats.Stat;

/**
 * Refills {@link ManaComponent} by the entity's {@link Stat#MANA_REGEN} per second, up to its maximum,
 * unless it has {@link TimeStoppedComponent}.
 */
public final class ManaSystem implements GameSystem {
    @Override
    public void update(World world, float delta) {
        world.eachEntity(ManaComponent.class, StatsComponent.class, (e, m, s) -> {
            if (!e.hasComponent(TimeStoppedComponent.class)) m.restore(s.value(Stat.MANA_REGEN) * delta);
        });
    }
}
