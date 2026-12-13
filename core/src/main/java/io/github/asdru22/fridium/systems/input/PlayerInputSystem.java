package io.github.asdru22.fridium.systems.input;

import com.badlogic.gdx.Gdx;
import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.abilities.Ability;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.ability.ManaComponent;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.combat.MeleeAttackComponent;
import io.github.asdru22.fridium.components.combat.RangedAttackComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.control.WasdMovementComponent;
import io.github.asdru22.fridium.components.net.PlayerInputComponent;
import io.github.asdru22.fridium.components.physics.JumpComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.physics.Collision;

import java.util.ArrayList;
import java.util.List;

/**
 * Server side: acts on each hero's {@link PlayerInputComponent}. Movement sets the horizontal velocity of a
 * {@link WasdMovementComponent}; a jump press jumps if on the floor; the aim point sets the {@link AimComponent}; an attack
 * press queues the next melee swing or shot; a finished combo casts the bound ability if the {@link ManaComponent} pays
 * for it, and reports the result to the player. Dying heroes ignore their input. Add it first.
 */
public final class PlayerInputSystem implements GameSystem {
	/** Casts found this tick, made after iterating because casting may spawn entities. */
	private final List<Cast> casts = new ArrayList<>();
	private final Level level;

	public PlayerInputSystem(Level level) {
		this.level = level;
	}

	@Override
	public void update(World world, float delta) {
		world.eachEntity(PlayerInputComponent.class, (e, in) -> {
			if (!e.hasComponent(DyingComponent.class)) act(e, in);
			in.jumps = 0;
			in.attacks = 0;
			in.combos.clear();
		});

		for (var c : casts) {
			var aim = c.caster.getComponent(AimComponent.class);
			if (aim.isEmpty()) continue;
			Gdx.app.log("Ability", c.ability.name());
			c.ability.cast(world, c.caster, aim.get().target);
			result(c.caster, c.ability.name() + " Cast", false);
		}
		casts.clear();
	}

	private void act(Entity e, PlayerInputComponent in) {
		var vel = e.getComponent(VelocityComponent.class);
		e.getComponent(WasdMovementComponent.class).ifPresent(m -> vel.ifPresent(v -> {
			v.v.x = in.move.x * m.speed();
			v.v.y = in.move.y * m.speed();
		}));

		var t = e.getComponent(TransformComponent.class);
		if (in.jumps > 0 && t.isPresent() && Collision.onGround(level, t.get().pos))
			e.getComponent(JumpComponent.class).ifPresent(j -> vel.ifPresent(v -> v.v.z = j.speed()));

		e.getComponent(AimComponent.class).ifPresent(aim -> {
			aim.target.set(in.aim);
			if (t.isEmpty()) return;
			float df = aim.target.x - t.get().pos.x;
			float dg = aim.target.y - t.get().pos.y;
			// Aiming at the entity's own feet keeps the last direction.
			if (df * df + dg * dg >= 0.01f) aim.dir.set(df, dg).nor();
		});

		if (in.attacks > 0) {
			e.getComponent(MeleeAttackComponent.class).ifPresent(m -> m.queued = true);
			e.getComponent(RangedAttackComponent.class).ifPresent(r -> r.queued = true);
		}

		var abilities = e.getComponent(AbilitiesComponent.class);
		for (var combo : in.combos) {
			var ability = abilities.map(a -> a.get(combo)).orElse(null);
			if (ability == null) continue;
			var mana = e.getComponent(ManaComponent.class);
			if (mana.isEmpty() || !mana.get().spend(ability.manaCost())) {
				result(e, "Not enough mana", true);
				continue;
			}
			casts.add(new Cast(e, ability));
		}
	}

	/** Queues a message for the hero's player, such as "Dash Cast". */
	private static void result(Entity hero, String text, boolean failed) {
		hero.getComponent(PlayerInputComponent.class).ifPresent(in -> {
			var r = new Protocol.CastResult();
			r.text = text;
			r.failed = failed;
			in.results.add(r);
		});
	}

	private record Cast(Entity caster, Ability ability) {
	}
}
