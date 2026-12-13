package io.github.asdru22.fridium.systems.input;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Buttons;
import io.github.asdru22.fridium.abilities.Ability;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.ability.ManaComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

import java.util.ArrayList;
import java.util.List;

/**
 * Reads mouse combos into {@link AbilitiesComponent}: a right click starts one, and after {@link AbilitiesComponent#COMBO_LENGTH} clicks
 * the bound ability is cast toward {@link AimComponent#target} if the entity's {@link ManaComponent} pays for it. A combo is dropped
 * after {@link #COMBO_WINDOW} seconds without a click. Left clicks inside a combo only count toward it and do not
 * attack ({@link AbilitiesComponent#clickTaken}). Add it before
 * {@link AttackInputSystem} and {@link ShootInputSystem}.
 */
public final class AbilityInputSystem implements GameSystem {
	/** Longest wait between two clicks of a combo, in seconds. */
	public static final float COMBO_WINDOW = 0.8f;
	/** Seconds the HUD shows the result of a combo: the ability cast, or that mana was short. */
	public static final float MESSAGE_SHOWN = 1.2f;

	/** Casts found this frame, made after iterating because casting may spawn entities. */
	private final List<Cast> casts = new ArrayList<>();

	@Override
	public void update(World world, float delta) {
		boolean left = Gdx.input.isButtonJustPressed(Buttons.LEFT);
		boolean right = !left && Gdx.input.isButtonJustPressed(Buttons.RIGHT);

		world.eachEntity(AbilitiesComponent.class, (e, a) -> {
			a.clickTaken = false;
			a.idle += delta;
			a.messageShown = Math.max(0, a.messageShown - delta);
			if (a.idle > COMBO_WINDOW) a.combo.setLength(0);
			if (!left && !right) return;
			// Only a right click starts a combo, so plain attacks never do.
			if (a.combo.isEmpty() && !right) return;

			if (left) a.clickTaken = true;
			a.combo.append(left ? 'L' : 'R');
			a.idle = 0;
			if (a.combo.length() < AbilitiesComponent.COMBO_LENGTH) return;

			var ability = a.get(a.combo.toString());
			a.combo.setLength(0);
			if (ability == null) return;
			var mana = e.getComponent(ManaComponent.class);
			if (mana.isEmpty() || !mana.get().spend(ability.manaCost())) {
				a.denials++;
				a.show("Not enough mana", true, MESSAGE_SHOWN);
				return;
			}
			casts.add(new Cast(e, ability));
		});

		for (var c : casts) {
			var target = c.caster.getComponent(AimComponent.class).map(aim -> aim.target).orElse(null);
			if (target == null) continue;
			Gdx.app.log("Ability", c.ability.name());
			c.ability.cast(world, c.caster, target);
			c.caster.getComponent(AbilitiesComponent.class).ifPresent(a -> {
				a.show(c.ability.name() + " Cast", false, MESSAGE_SHOWN);
			});
		}
		casts.clear();
	}

	private record Cast(Entity caster, Ability ability) {
	}
}
