package io.github.asdru22.fridium.systems;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.Dying;
import io.github.asdru22.fridium.components.Health;
import io.github.asdru22.fridium.components.Jump;
import io.github.asdru22.fridium.components.MeleeAttack;
import io.github.asdru22.fridium.components.MouseAim;
import io.github.asdru22.fridium.components.Transform;
import io.github.asdru22.fridium.components.Velocity;
import io.github.asdru22.fridium.components.WasdMovement;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * When an entity's {@link Health} reaches 0, gives it {@link Dying}, takes away its controls and bursts particles
 * from it. Despawns it once the dying animation ends. Knockback keeps sliding the body while it fades.
 */
public final class DeathSystem implements GameSystem {
	private final RandomGenerator rng;
	/** Where entities died this frame; particles spawn after iterating because spawning changes the entity list. */
	private final List<Vector3> deaths = new ArrayList<>();

	public DeathSystem(RandomGenerator rng) {
		this.rng = rng;
	}

	@Override
	public void update(World world, float delta) {
		world.eachEntity(Health.class, (e, h) -> {
			if (!h.isDead()) return;
			var dying = e.getComponent(Dying.class);
			if (dying.isPresent()) {
				dying.get().tick(delta);
				if (dying.get().finished()) world.despawn(e);
				return;
			}
			e.addComponent(Dying.class, new Dying())
					.removeComponent(WasdMovement.class)
					.removeComponent(Jump.class)
					.removeComponent(MeleeAttack.class)
					.removeComponent(MouseAim.class);
			e.getComponent(Velocity.class).ifPresent(v -> v.v.set(0, 0, Math.min(v.v.z, 0)));
			e.getComponent(Transform.class).ifPresent(t -> deaths.add(t.pos.cpy()));
		});

		for (var pos : deaths) ParticleSystem.deathBurst(world, pos, rng);
		deaths.clear();
	}
}
