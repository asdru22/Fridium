package io.github.asdru22.fridium.components.combat;

import io.github.asdru22.fridium.content.effects.EffectDef;
import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.stats.Loadout;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.stats.StatNode;
import io.github.asdru22.fridium.stats.Strength;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

public final class StatsComponent implements Component {
    private final Map<Stat, Double> base = new EnumMap<>(Stat.class);
    private final StatNode root = StatNode.group();
    private final StatNode equipment = StatNode.group();
    private final StatNode skills = StatNode.group();
    private final StatNode effects = StatNode.group();
    /**
     * What the level of the worn weapon makes of its abilities.
     */
    private Strength strength = Strength.NONE;

    public StatsComponent() {
        root.addChild(equipment);
        root.addChild(skills);
        root.addChild(effects);
    }

    /**
     * Adds the modifiers of an unlocked skill, built with its own {@link io.github.asdru22.fridium.stats.Source}.
     */
    public void learn(StatNode skill) {
        skills.addChild(skill);
    }

    /**
     * Takes away the modifiers of every skill.
     */
    public void forgetSkills() {
        skills.clearChildren();
    }

    public StatsComponent with(Stat stat, double value) {
        base.put(stat, value);
        return this;
    }

    /**
     * Replaces every base value; the modifiers stay.
     */
    public void setBase(Map<Stat, Double> values) {
        base.clear();
        base.putAll(values);
    }

    /**
     * The stat with every modifier applied. A stat without a base value starts from 0, so equipment alone can grant
     * stats such as {@link Stat#RANGE} or {@link Stat#KNOCKBACK}.
     */
    public double value(Stat stat) {
        return root.evaluate(stat, base.getOrDefault(stat, 0.0));
    }

    /**
     * How strong {@code percent}, a stat counted in percent such as {@link Stat#DASH_POWER}, makes what it is for: 1 at
     * 0, 1.2 at 20.
     */
    public double power(Stat percent) {
        return 1 + value(percent) / 100;
    }

    /**
     * Replaces every equipment modifier, and the {@link #strength}, with those of {@code loadout}.
     */
    public void setEquipment(Loadout loadout) {
        equipment.clearChildren();
        equipment.addChild(loadout.stats());
        strength = loadout.strength();
    }

    /**
     * What the level of the worn weapon makes of flat damage and heals of abilities; {@link Strength#NONE} without one.
     */
    public Strength strength() {
        return strength;
    }

    /**
     * Adds the modifiers of a timed effect at {@code power} ({@link EffectDef#stats(float)}), until
     * {@link #removeEffect}.
     */
    public void addEffect(EffectDef effect, float power) {
        effects.addChild(effect.stats(power));
    }

    public void removeEffect(EffectDef effect) {
        root.removeAllFrom(effect.source());
    }

    public Optional<Double> damage(boolean crit) {
        return Optional.ofNullable(base.get(Stat.DAMAGE)).map(b -> root.damage(b, base.getOrDefault(Stat.CRIT_MULTIPLIER, 1.0), crit));
    }

    /**
     * Damage of an ability that deals {@code abilityBase} flat damage at level 1, grown by the worn weapon's level
     * ({@link #strength}), then through {@link Stat#ABILITY_DAMAGE}. With neither, this is {@code abilityBase}.
     */
    public double abilityDamage(double abilityBase) {
        return abilityDamage(abilityBase, strength);
    }

    /**
     * {@link #abilityDamage(double)} of {@code strength} in place of what the weapon worn now gives, such as that a totem
     * was planted with. Flat {@link Stat#ABILITY_DAMAGE} is added as it is: that of an enchantment has grown with its own
     * item.
     */
    public double abilityDamage(double abilityBase, Strength strength) {
        return root.evaluate(Stat.ABILITY_DAMAGE, abilityBase * strength.damage() + base.getOrDefault(Stat.ABILITY_DAMAGE, 0.0));
    }
}
