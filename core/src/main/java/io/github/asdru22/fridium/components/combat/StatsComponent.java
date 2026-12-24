package io.github.asdru22.fridium.components.combat;

import io.github.asdru22.fridium.content.effects.EffectDef;
import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.stats.Loadout;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.stats.StatNode;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

public final class StatsComponent implements Component {
    private final Map<Stat, Double> base = new EnumMap<>(Stat.class);
    private final StatNode root = StatNode.group();
    private final StatNode equipment = StatNode.group();
    private final StatNode skills = StatNode.group();
    private final StatNode effects = StatNode.group();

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

    public StatsComponent with(Stat stat, double value) {
        base.put(stat, value);
        return this;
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
     * Replaces every equipment modifier with those of {@code loadout}.
     */
    public void setEquipment(Loadout loadout) {
        equipment.clearChildren();
        equipment.addChild(loadout.stats());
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
     * Damage of an ability that deals {@code abilityBase} flat damage, through {@link Stat#ABILITY_DAMAGE}. With no
     * base value or modifiers for that stat, this is {@code abilityBase}.
     */
    public double abilityDamage(double abilityBase) {
        return root.evaluate(Stat.ABILITY_DAMAGE, abilityBase + base.getOrDefault(Stat.ABILITY_DAMAGE, 0.0));
    }
}
