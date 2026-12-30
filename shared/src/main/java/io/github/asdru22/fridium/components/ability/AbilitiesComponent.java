package io.github.asdru22.fridium.components.ability;

import io.github.asdru22.fridium.content.abilities.Ability;
import io.github.asdru22.fridium.content.abilities.AbilityUpgrade;
import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The abilities a character casts with mouse combos: a right click followed by two more clicks, written as a string
 * of {@code L} and {@code R}, such as {@code "RLR"}. Combos start with a right click so plain left-click attacks never
 * start one. Server side: it holds the bound abilities, which
 * {@link io.github.asdru22.fridium.systems.input.PlayerInputSystem} casts, and the upgrades they ask for. The
 * client's combo in progress is its {@link ComboComponent}.
 */
public final class AbilitiesComponent implements Component {
    public static final int COMBO_LENGTH = 3;
    private final Map<String, Ability> byCombo = new HashMap<>();
    private final List<AbilityUpgrade> upgrades = new ArrayList<>();
    /**
     * Every ability ever bound: also one whose combo casts a changed version by now, as its last cast may still go on.
     */
    private final Set<Ability> known = new LinkedHashSet<>();

    public AbilitiesComponent bind(String combo, Ability ability) {
        if (!combo.matches("R[LR]{" + (COMBO_LENGTH - 1) + "}"))
            throw new IllegalArgumentException("Combo must be R then " + (COMBO_LENGTH - 1) + " of L or R: " + combo);
        byCombo.put(combo, ability);
        known.add(ability);
        return this;
    }

    public Ability get(String combo) {
        return byCombo.get(combo);
    }

    /**
     * Adds {@code upgrade} to the abilities that ask for its kind, whether they are bound yet or not.
     */
    public AbilitiesComponent upgrade(AbilityUpgrade upgrade) {
        upgrades.add(upgrade);
        return this;
    }

    /**
     * The upgrades of {@code kind}, an ability's own upgrade interface, in the order they were added.
     */
    public <T extends AbilityUpgrade> List<T> upgrades(Class<T> kind) {
        return upgrades.stream().filter(kind::isInstance).map(kind::cast).toList();
    }

    /**
     * Forgets every ability and upgrade of {@code self}, whose abilities these are, and ends what they left on it
     * ({@link Ability#forgotten}). Cooldowns are not kept here, so they run on.
     */
    public void forget(Entity self) {
        known.forEach(ability -> ability.forgotten(self));
        upgrades.forEach(upgrade -> upgrade.forgotten(self));
        known.clear();
        upgrades.clear();
        byCombo.clear();
    }
}
