package io.github.asdru22.fridium.components.ability;

import io.github.asdru22.fridium.abilities.Ability;
import io.github.asdru22.fridium.ecs.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * The abilities a character casts with mouse combos: a right click followed by two more clicks, written as a string
 * of {@code L} and {@code R}, such as {@code "RLR"}. Combos start with a right click so plain left-click attacks never
 * start one. On the server it holds the bound abilities, which
 * {@link io.github.asdru22.fridium.systems.input.PlayerInputSystem} casts. On a client's own hero it holds the combo in
 * progress, which {@link io.github.asdru22.fridium.systems.input.ClientInputSystem} reads into {@link #combo}, and the
 * HUD's message.
 */
public final class AbilitiesComponent implements Component {
    public static final int COMBO_LENGTH = 3;
    /**
     * Seconds the HUD shows the result of a combo: the ability cast, or that mana was short.
     */
    public static final float MESSAGE_SHOWN = 1.2f;
    /**
     * Clicks of the combo in progress, such as {@code "LR"}; empty when none is.
     */
    public final StringBuilder combo = new StringBuilder();
    private final Map<String, Ability> byCombo = new HashMap<>();
    /**
     * Seconds since the last click of the combo in progress.
     */
    public float idle;
    /**
     * Counts casts refused for lack of mana, so the HUD can react to each one.
     */
    public int denials;
    /**
     * Text the HUD shows about the last combo, such as "Arrow Rain Cast"; null before the first.
     */
    public String message;
    /**
     * Whether {@link #message} reports a failure, such as a cast refused for lack of mana.
     */
    public boolean messageFailed;
    /**
     * Seconds the HUD keeps showing {@link #message}.
     */
    public float messageShown;

    /**
     * Shows {@code text} on the HUD for {@link #MESSAGE_SHOWN} seconds.
     */
    public void show(String text, boolean failed) {
        message = text;
        messageFailed = failed;
        messageShown = MESSAGE_SHOWN;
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
}
