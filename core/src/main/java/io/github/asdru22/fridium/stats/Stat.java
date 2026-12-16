package io.github.asdru22.fridium.stats;

import io.github.asdru22.fridium.abilities.LightBeamAbility;

public enum Stat {
    MAX_HEALTH(1),
    DAMAGE(0),
    CRIT_CHANCE(0),
    CRIT_MULTIPLIER(0),
    DEFENSE(0),
    DODGE_CHANCE(0),
    /**
     * Reach of the weapon's {@link io.github.asdru22.fridium.combat.AttackShape}, in tiles.
     */
    RANGE(0),
    /**
     * Distance a hit pushes its target, in tiles.
     */
    KNOCKBACK(0),
    /**
     * Attacks per second. The wait after each attack is its inverse; at 0 the entity cannot attack.
     */
    ATTACK_SPEED(0),
    /**
     * Most mana the entity can hold; like {@link #MAX_HEALTH}, read once when its {@link io.github.asdru22.fridium.components.ability.ManaComponent} is made.
     */
    MAX_MANA(0),
    /**
     * Mana regained per second.
     */
    MANA_REGEN(0),
    /**
     * Scales the flat damage of abilities. Flat modifiers and a base value add to the ability's own damage, then
     * percent and multiplier modifiers scale it. Ability hits never crit.
     */
    ABILITY_DAMAGE(0),
    /**
     * Arrows added to each Arrow Rain, on top of {@link io.github.asdru22.fridium.abilities.ArrowRainAbility#ARROWS}.
     */
    ARROW_RAIN_ARROWS(0),
    /**
     * Tiles added to the reach of each Light Beam, on top of {@link LightBeamAbility#RANGE}.
     */
    LIGHT_BEAM_RANGE(0),
    /**
     * Times each Light Beam bounces off walls. With any, it flies level instead of fizzling out at its range.
     */
    LIGHT_BEAM_BOUNCES(0),
    /**
     * Percent taken off the cooldown of active artefacts: 10 makes them ready again 10% sooner. At most 80, so an
     * artefact never becomes free to spam.
     */
    ARTEFACT_COOLDOWN(0, 80);

    final double min, max;

    /**
     * A stat of at least {@code min}, with no maximum.
     */
    Stat(double min) {
        this(min, Double.POSITIVE_INFINITY);
    }

    Stat(double min, double max) {
        this.min = min;
        this.max = max;
    }

    /**
     * {@code v} kept between this stat's minimum and maximum.
     */
    public double clamp(double v) {
        return Math.clamp(v, min, max);
    }
}
