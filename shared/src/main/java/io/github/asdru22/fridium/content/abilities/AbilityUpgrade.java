package io.github.asdru22.fridium.content.abilities;

import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.DescriptionArgs;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.Map;

/**
 * Something a skill makes an ability do beyond what stats can say. Each ability that can be upgraded extends this with
 * an interface of its own, in the style of {@link io.github.asdru22.fridium.combat.Perk}: hooks that do nothing by
 * default. The ability calls them on every upgrade of its kind the caster has
 * ({@link io.github.asdru22.fridium.components.ability.AbilitiesComponent#upgrades}) and never asks which skill gave
 * them, so a new upgrade is a new class. One instance serves every hero: it holds no state. As {@link DescriptionArgs},
 * it gives the numbers its skill's description names; none unless it overrides {@link #args}.
 */
public interface AbilityUpgrade extends DescriptionArgs {
    @Override
    default Map<String, Double> args(StatsComponent stats) {
        return Map.of();
    }

    /**
     * {@code self} forgets the skill that gave this: ends what this left on it. Called as
     * {@link Ability#forgotten} is, after it.
     */
    default void forgotten(Entity self) {
    }
}
