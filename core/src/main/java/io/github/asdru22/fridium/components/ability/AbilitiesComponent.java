package io.github.asdru22.fridium.components.ability;

import io.github.asdru22.fridium.content.abilities.Ability;
import io.github.asdru22.fridium.ecs.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * The abilities a character casts with mouse combos: a right click followed by two more clicks, written as a string
 * of {@code L} and {@code R}, such as {@code "RLR"}. Combos start with a right click so plain left-click attacks never
 * start one. Server side: it holds the bound abilities, which
 * {@link io.github.asdru22.fridium.systems.input.PlayerInputSystem} casts. The client's combo in progress is its
 * {@link ComboComponent}.
 */
public final class AbilitiesComponent implements Component {
    public static final int COMBO_LENGTH = 3;
    private final Map<String, Ability> byCombo = new HashMap<>();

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
