package io.github.asdru22.fridium.entities;

import io.github.asdru22.fridium.components.*;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.systems.PhysicsSystem;

/**
 * The components every player character shares: movement, jumping, the camera, health, mana and mouse aim, and a
 * shadow.
 */
final class Hero {
	private Hero() {
	}

	static Entity spawn(World world, Stats stats, Attacker attacker, Visual visual, float f, float g) {
		return world.spawn()
				.addComponent(Transform.class, new Transform(f, g, PhysicsSystem.FLOOR_H))
				.addComponent(Velocity.class, new Velocity())
				.addComponent(Gravity.class, new Gravity(30))
				.addComponent(WasdMovement.class, new WasdMovement(4))
				.addComponent(Jump.class, new Jump(9))
				.addComponent(CameraTarget.class, new CameraTarget())
				.addComponent(Player.class, new Player())
				.addComponent(Facing.class, new Facing(Facing.Direction.DOWN_RIGHT))
				.addComponent(Stats.class, stats)
				.addComponent(Health.class, new Health(stats.get(Stat.MAX_HEALTH).orElseThrow()))
				.addComponent(Mana.class, new Mana(stats.value(Stat.MAX_MANA)))
				.addComponent(Attacker.class, attacker)
				.addComponent(Aim.class, new Aim())
				.addComponent(MouseAim.class, new MouseAim())
				.addComponent(Animator.class, new Animator())
				.addComponent(Shadow.class, new Shadow(9, 3))
				.addComponent(Visual.class, visual);
	}
}
