package io.github.asdru22.fridium.systems;

import io.github.asdru22.fridium.components.Mana;
import io.github.asdru22.fridium.components.Stats;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.stats.Stat;

/** Refills {@link Mana} by the entity's {@link Stat#MANA_REGEN} per second, up to its maximum. */
public final class ManaSystem implements GameSystem {
	@Override
	public void update(World world, float delta) {
		world.each(Mana.class, Stats.class, (m, s) -> m.restore(s.value(Stat.MANA_REGEN) * delta));
	}
}
