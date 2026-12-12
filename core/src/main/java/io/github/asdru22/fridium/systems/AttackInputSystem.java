package io.github.asdru22.fridium.systems;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Buttons;
import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.components.Aim;
import io.github.asdru22.fridium.components.Animator;
import io.github.asdru22.fridium.components.Facing;
import io.github.asdru22.fridium.components.Health;
import io.github.asdru22.fridium.components.MeleeAttack;
import io.github.asdru22.fridium.components.Transform;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

import java.util.random.RandomGenerator;

/**
 * On left click, entities with {@link MeleeAttack} and {@link Aim} attack toward their aim and hit every entity with
 * {@link Health} inside the attack's shape. Each target gets its own damage and crit roll.
 */
public final class AttackInputSystem implements GameSystem {
	/** How wide a target counts as, in tiles. A Hitbox component would replace this later. */
	private static final float TARGET_RADIUS = 0.3f;

	private final RandomGenerator rng;
	private final Vector2 offset = new Vector2();
	private final Vector2 screenDir = new Vector2();

	public AttackInputSystem(RandomGenerator rng) {
		this.rng = rng;
	}

	@Override
	public void update(World world, float delta) {
		world.each(MeleeAttack.class, m -> m.timer = Math.max(0, m.timer - delta));
		if (!Gdx.input.isButtonJustPressed(Buttons.LEFT)) return;

		world.eachEntity(MeleeAttack.class, Transform.class, (attacker, melee, at) -> {
			if (melee.timer > 0) return;
			var aim = attacker.getComponent(Aim.class);
			if (aim.isEmpty()) return;
			var dir = aim.get().dir;

			melee.timer = melee.cooldown;
			attacker.getComponent(Animator.class).ifPresent(a -> a.play(Animator.Action.ATTACK));
			attacker.getComponent(Facing.class).ifPresent(f -> {
				Iso.worldToScreenDir(dir, screenDir);
				f.direction = f.direction.toward(screenDir.x, screenDir.y);
			});

			world.eachEntity(Health.class, Transform.class, (target, health, t) -> {
				if (target == attacker) return;
				offset.set(t.pos.x - at.pos.x, t.pos.y - at.pos.y);
				if (!melee.shape.hits(offset, dir, TARGET_RADIUS)) return;

				Combat.attack(attacker, rng).ifPresent(hit -> {
					Combat.applyHit(target, hit);
					Gdx.app.log("Combat", "hit %.1f%s, target health %.1f"
							.formatted(hit.amount(), hit.crit() ? " (crit)" : "", health.current()));
				});
			});
		});
	}
}
