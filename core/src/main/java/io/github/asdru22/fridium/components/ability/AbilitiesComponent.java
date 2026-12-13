package io.github.asdru22.fridium.components.ability;

import io.github.asdru22.fridium.abilities.Ability;
import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.HashMap;
import java.util.Map;

/**
 * The abilities a character casts with mouse combos: a right click followed by two more clicks, written as a string
 * of {@code L} and {@code R}, such as {@code "RLR"}. Combos start with a right click so plain left-click attacks never
 * start one. {@link io.github.asdru22.fridium.systems.AbilityInputSystem}
 * reads the clicks into {@link #combo}.
 */
public final class AbilitiesComponent implements Component {
	public static final int COMBO_LENGTH = 3;

	private final Map<String, Ability> byCombo = new HashMap<>();
	/** Clicks of the combo in progress, such as {@code "LR"}; empty when none is. */
	public final StringBuilder combo = new StringBuilder();
	/** Seconds since the last click of the combo in progress. */
	public float idle;
	/** True on a frame whose left click belongs to a combo, so it must not also attack. */
	public boolean clickTaken;
	/** Counts casts refused for lack of mana, so the HUD can react to each one. */
	public int denials;
	/** Text the HUD shows about the last combo, such as "Arrow Rain Cast"; null before the first. */
	public String message;
	/** Whether {@link #message} reports a failure, such as a cast refused for lack of mana. */
	public boolean messageFailed;
	/** Seconds the HUD keeps showing {@link #message}. */
	public float messageShown;

	/** Shows {@code text} on the HUD for {@code seconds}. */
	public void show(String text, boolean failed, float seconds) {
		message = text;
		messageFailed = failed;
		messageShown = seconds;
	}

	public AbilitiesComponent bind(String combo, Ability ability) {
		if (!combo.matches("R[LR]{" + (COMBO_LENGTH - 1) + "}"))
			throw new IllegalArgumentException("Combo must be R then " + (COMBO_LENGTH - 1) + " of L or R: " + combo);
		byCombo.put(combo, ability);
		return this;
	}

	public Ability get(String combo) {
		return byCombo.get(combo);
	}

	/** Whether this frame's left click on {@code e} is part of a combo rather than an attack. */
	public static boolean takesClick(Entity e) {
		return e.getComponent(AbilitiesComponent.class).filter(a -> a.clickTaken).isPresent();
	}
}
