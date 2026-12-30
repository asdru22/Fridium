package io.github.asdru22.fridium.content.abilities;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.DescriptionArgs;
import io.github.asdru22.fridium.content.effects.EffectDef;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.stats.Stat;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Gives {@code effect} to its {@code targets} for {@link #seconds} at {@link #power}, both read from the caster's stats.
 * Casting again while it lasts starts it over. Made with {@link #builder}.
 *
 * @param id          unique, sent over the network
 * @param baseCost    mana it takes
 * @param effect      the effect its targets get
 * @param duration    how long the effect lasts, in seconds, before {@code secondsStat}
 * @param secondsStat the stat of the caster that adds seconds to {@code duration}; null for none
 * @param powerStat   the stat of the caster that makes the effect stronger, in percent; null for none
 * @param cooldown    seconds before it can be cast again, before {@link Stat#COOLDOWN_REDUCTION}; 0 for none
 * @param targets     who gets the effect
 */
public record EffectAbility(String id, double baseCost, EffectDef effect, float duration, Stat secondsStat,
                            Stat powerStat, float cooldown, EffectTargets targets) implements Ability {
    public EffectAbility {
        Objects.requireNonNull(effect, id + ": no effect");
        Objects.requireNonNull(targets, id + ": no targets");
        if (duration <= 0) throw new IllegalArgumentException(id + ": duration must be positive");
        if (baseCost < 0) throw new IllegalArgumentException(id + ": mana cost must not be negative");
        if (cooldown < 0) throw new IllegalArgumentException(id + ": cooldown must not be negative");
    }

    /**
     * Starts an ability that gives {@code effect}.
     */
    public static EffectAbilityBuilder builder(String id, EffectDef effect) {
        return new EffectAbilityBuilder(id, effect);
    }

    @Override
    public double manaCost(StatsComponent stats) {
        return baseCost;
    }

    /**
     * Seconds the effect lasts when cast with {@code stats}.
     */
    public float seconds(StatsComponent stats) {
        return secondsStat == null ? duration : duration + (float) stats.value(secondsStat);
    }

    /**
     * How strong the effect is when cast with {@code stats}: 1 as defined, 1.2 for 20% more.
     */
    public float power(StatsComponent stats) {
        return powerStat == null ? 1 : (float) stats.power(powerStat);
    }

    /**
     * What the effect changes at its {@link #power}, by stat (percent bonuses in percent), its rules' numbers, the
     * {@code seconds} it lasts, and its targets' numbers (such as {@code radius}).
     */
    @Override
    public Map<String, Double> args(StatsComponent stats) {
        var args = new HashMap<>(DescriptionArgs.of(effect.stats(power(stats))).args(stats));
        for (var rule : effect.rules()) args.putAll(rule.args(stats));
        args.put("seconds", (double) seconds(stats));
        args.putAll(targets.args(stats));
        return args;
    }

    @Override
    public void cast(World world, Entity caster, Vector2 target) {
        var own = caster.getComponent(StatsComponent.class).orElseGet(StatsComponent::new);
        // Read once, before anyone gets it: the effect may change the caster's own stats.
        float seconds = seconds(own), power = power(own);
        targets.each(world, caster, e -> e.getComponent(StatsComponent.class).ifPresent(stats ->
            e.getComponent(EffectsComponent.class).ifPresent(fx -> fx.apply(stats, effect, seconds, power))));
    }

    @Override
    public void forgotten(Entity self) {
        EffectsComponent.end(self, effect);
    }
}
