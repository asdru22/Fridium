package io.github.asdru22.fridium.entities;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.components.ai.ChaseAIComponent;
import io.github.asdru22.fridium.components.combat.AttackerComponent;
import io.github.asdru22.fridium.components.combat.EnemyAttackComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.net.NetKindComponent;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.components.render.AnimatorComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.NetKind;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;

/** A server-side enemy that chases the nearest player and strikes in melee. Clients add its sprite and health bar. */
public final class Orc {
	private Orc() {
	}

	public static Entity spawn(World world, float f, float g) {
		return world.spawn()
				.addComponent(TransformComponent.class, new TransformComponent(f, g, PhysicsSystem.FLOOR_H))
				.addComponent(VelocityComponent.class, new VelocityComponent())
				// Slower than the player, so they can be outrun; they notice the player at 5 tiles and give up past 8.
				.addComponent(ChaseAIComponent.class, new ChaseAIComponent(2.5f, 5, 8, 0.8f))
				.addComponent(FacingComponent.class, new FacingComponent(FacingComponent.Direction.DOWN_LEFT))
				.addComponent(StatsComponent.class, new StatsComponent().with(Stat.MAX_HEALTH, 5).with(Stat.DAMAGE, 8))
				.addComponent(AttackerComponent.class, new AttackerComponent(Hit.Kind.MELEE))
				// Strikes within 1 tile after a 0.35 s wind-up, at most every 1.2 s.
				.addComponent(EnemyAttackComponent.class, new EnemyAttackComponent(1.4f, 0.3f, 1.2f, 0.3f))
				.addComponent(HealthComponent.class, new HealthComponent(100))
				.addComponent(AnimatorComponent.class, new AnimatorComponent())
				.addComponent(NetKindComponent.class, new NetKindComponent(NetKind.ORC));
	}
}
