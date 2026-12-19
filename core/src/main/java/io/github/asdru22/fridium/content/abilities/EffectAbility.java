package io.github.asdru22.fridium.content.abilities;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.DescriptionArgs;
import io.github.asdru22.fridium.content.effects.EffectDef;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Gives {@code effect} for {@code duration} to its {@code targets}. Casting again while it lasts starts it over. Made
 * with {@link #builder}.
 *
 * @param id       unique, sent over the network
 * @param manaCost mana it takes
 * @param effect   the effect its targets get
 * @param duration how long the effect lasts, in seconds
 * @param cooldown seconds before it can be cast again, before
 *                 {@link io.github.asdru22.fridium.stats.Stat#COOLDOWN_REDUCTION}; 0 for none
 * @param targets  who gets the effect
 */
public record EffectAbility(String id, double manaCost, EffectDef effect, float duration, float cooldown,
                            EffectTargets targets) implements Ability {
    public EffectAbility {
        Objects.requireNonNull(effect, id + ": no effect");
        Objects.requireNonNull(targets, id + ": no targets");
        if (duration <= 0) throw new IllegalArgumentException(id + ": duration must be positive");
        if (manaCost < 0) throw new IllegalArgumentException(id + ": mana cost must not be negative");
        if (cooldown < 0) throw new IllegalArgumentException(id + ": cooldown must not be negative");
    }

    /**
     * Starts an ability that gives {@code effect}.
     */
    public static EffectAbilityBuilder builder(String id, EffectDef effect) {
        return new EffectAbilityBuilder(id, effect);
    }

    /**
     * What the effect changes, by stat (percent bonuses in percent), the {@code seconds} it lasts, and its targets'
     * numbers (such as {@code radius}).
     */
    @Override
    public Map<String, Double> args(StatsComponent stats) {
        var args = new HashMap<>(DescriptionArgs.of(effect.stats()).args(stats));
        args.put("seconds", (double) duration);
        args.putAll(targets.args(stats));
        return args;
    }

    @Override
    public void cast(World world, Entity caster, Vector2 target) {
        targets.each(world, caster, e -> e.getComponent(StatsComponent.class).ifPresent(stats ->
            e.getComponent(EffectsComponent.class).ifPresent(fx -> fx.apply(stats, effect, duration))));
    }
}
