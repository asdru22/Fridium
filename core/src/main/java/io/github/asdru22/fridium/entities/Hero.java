package io.github.asdru22.fridium.entities;

import io.github.asdru22.fridium.components.ability.ManaComponent;
import io.github.asdru22.fridium.components.camera.CameraTargetComponent;
import io.github.asdru22.fridium.components.combat.AttackerComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.control.MouseAimComponent;
import io.github.asdru22.fridium.components.control.PlayerComponent;
import io.github.asdru22.fridium.components.control.WasdMovementComponent;
import io.github.asdru22.fridium.components.physics.*;
import io.github.asdru22.fridium.components.render.AnimatorComponent;
import io.github.asdru22.fridium.components.render.ShadowComponent;
import io.github.asdru22.fridium.components.render.VisualComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;
/**
 * The components every player character shares: movement, jumping, the camera, health, mana and mouse aim, and a
 * shadow.
 */
final class Hero {
	private Hero() {
	}

	static Entity spawn(World world, StatsComponent stats, AttackerComponent attackerComponent, VisualComponent visualComponent, float f, float g) {
		return world.spawn()
				.addComponent(TransformComponent.class, new TransformComponent(f, g, PhysicsSystem.FLOOR_H))
				.addComponent(VelocityComponent.class, new VelocityComponent())
				.addComponent(GravityComponent.class, new GravityComponent(30))
				.addComponent(WasdMovementComponent.class, new WasdMovementComponent(4))
				.addComponent(JumpComponent.class, new JumpComponent(9))
				.addComponent(CameraTargetComponent.class, new CameraTargetComponent())
				.addComponent(PlayerComponent.class, new PlayerComponent())
				.addComponent(FacingComponent.class, new FacingComponent(FacingComponent.Direction.DOWN_RIGHT))
				.addComponent(StatsComponent.class, stats)
				.addComponent(HealthComponent.class, new HealthComponent(stats.get(Stat.MAX_HEALTH).orElseThrow()))
				.addComponent(ManaComponent.class, new ManaComponent(stats.value(Stat.MAX_MANA)))
				.addComponent(AttackerComponent.class, attackerComponent)
				.addComponent(AimComponent.class, new AimComponent())
				.addComponent(MouseAimComponent.class, new MouseAimComponent())
				.addComponent(AnimatorComponent.class, new AnimatorComponent())
				.addComponent(ShadowComponent.class, new ShadowComponent(9, 3))
				.addComponent(VisualComponent.class, visualComponent);
	}
}
