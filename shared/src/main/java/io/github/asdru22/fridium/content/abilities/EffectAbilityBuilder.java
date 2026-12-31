package io.github.asdru22.fridium.content.abilities;

import io.github.asdru22.fridium.content.effects.EffectDef;
import io.github.asdru22.fridium.physics.ReachShape.Sphere;
import io.github.asdru22.fridium.stats.Stat;

/**
 * Builds an {@link EffectAbility}, started by {@link EffectAbility#builder}. The duration must be set; mana cost and
 * cooldown are 0, no stat changes the effect's time or power, and it goes to the caster alone unless set.
 */
public final class EffectAbilityBuilder {
    private final String id;
    private final EffectDef effect;
    private double manaCost;
    private float duration;
    private Stat secondsStat;
    private Stat powerStat;
    private float cooldown;
    private EffectTargets targets = new EffectTargets.Self();

    EffectAbilityBuilder(String id, EffectDef effect) {
        this.id = id;
        this.effect = effect;
    }

    public EffectAbilityBuilder manaCost(double manaCost) {
        this.manaCost = manaCost;
        return this;
    }

    /**
     * Seconds the effect lasts.
     */
    public EffectAbilityBuilder duration(float duration) {
        this.duration = duration;
        return this;
    }

    /**
     * The stat of the caster that adds seconds to the {@link #duration}, such as {@link Stat#BRACE_SECONDS}.
     */
    public EffectAbilityBuilder secondsFrom(Stat stat) {
        this.secondsStat = stat;
        return this;
    }

    /**
     * The stat of the caster that makes the effect stronger, in percent, such as {@link Stat#BRACE_POWER}.
     */
    public EffectAbilityBuilder powerFrom(Stat stat) {
        this.powerStat = stat;
        return this;
    }

    /**
     * Seconds before it can be cast again, before {@link Stat#COOLDOWN_REDUCTION}.
     */
    public EffectAbilityBuilder cooldown(float cooldown) {
        this.cooldown = cooldown;
        return this;
    }

    /**
     * Gives the effect to every living ally within {@code radius} tiles of the caster, the caster included, instead of
     * the caster alone.
     */
    public EffectAbilityBuilder allies(float radius) {
        this.targets = new EffectTargets.AlliesWithin(new Sphere(radius));
        return this;
    }

    /**
     * The ability, for a constant in {@link Abilities} or a test.
     *
     * @throws NullPointerException     if the effect is missing
     * @throws IllegalArgumentException for a duration that is not positive, or a negative mana cost or cooldown
     */
    public EffectAbility build() {
        return new EffectAbility(id, manaCost, effect, duration, secondsStat, powerStat, cooldown, targets);
    }
}
