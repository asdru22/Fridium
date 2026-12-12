package io.github.asdru22.fridium.systems;

import io.github.asdru22.fridium.components.HitFlash;
import io.github.asdru22.fridium.components.Invulnerable;
import io.github.asdru22.fridium.components.Knockback;
import io.github.asdru22.fridium.components.Transform;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

/** Counts down invulnerability frames and hit flashes, and slides knocked-back entities. */
public final class HitReactionSystem implements GameSystem {
	@Override
	public void update(World world, float delta) {
		world.each(Invulnerable.class, i -> i.tick(delta));
		world.each(HitFlash.class, f -> f.tick(delta));
		world.each(Knockback.class, Transform.class, (k, t) -> k.step(t.pos, delta));
	}
}
