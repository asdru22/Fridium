package io.github.asdru22.fridium.systems.combat;

import io.github.asdru22.fridium.components.combat.InvulnerableComponent;
import io.github.asdru22.fridium.components.physics.KnockbackComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.render.HitFlashComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

/** Counts down invulnerability frames and hit flashes, and slides knocked-back entities. */
public final class HitReactionSystem implements GameSystem {
	@Override
	public void update(World world, float delta) {
		world.each(InvulnerableComponent.class, i -> i.tick(delta));
		world.each(HitFlashComponent.class, f -> f.tick(delta));
		world.each(KnockbackComponent.class, TransformComponent.class, (k, t) -> k.step(t.pos, delta));
	}
}
