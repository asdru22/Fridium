package io.github.asdru22.fridium.systems.combat;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.MeleeAttackComponent;
import io.github.asdru22.fridium.components.control.MouseAimComponent;
import io.github.asdru22.fridium.components.control.WasdMovementComponent;
import io.github.asdru22.fridium.components.physics.JumpComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.systems.render.ParticleSystem;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * When an entity's {@link HealthComponent} reaches 0, gives it {@link DyingComponent}, takes away its controls and bursts particles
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
		world.eachEntity(HealthComponent.class, (e, h) -> {
			if (!h.isDead()) return;
			var dying = e.getComponent(DyingComponent.class);
			if (dying.isPresent()) {
				dying.get().tick(delta);
				if (dying.get().finished()) world.despawn(e);
				return;
			}
			e.addComponent(DyingComponent.class, new DyingComponent())
					.removeComponent(WasdMovementComponent.class)
					.removeComponent(JumpComponent.class)
					.removeComponent(MeleeAttackComponent.class)
					.removeComponent(MouseAimComponent.class);
			e.getComponent(VelocityComponent.class).ifPresent(v -> v.v.set(0, 0, Math.min(v.v.z, 0)));
			e.getComponent(TransformComponent.class).ifPresent(t -> deaths.add(t.pos.cpy()));
		});

		for (var pos : deaths) ParticleSystem.deathBurst(world, pos, rng);
		deaths.clear();
	}
}
