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

/**
 * Gives the caster {@code effect} for {@code seconds}. Casting again while it lasts starts it over.
 *
 * @param id       unique, sent over the network
 * @param manaCost mana it takes
 * @param effect   the effect the caster gets
 * @param duration  how long the effect lasts, in seconds
 */
public record EffectAbility(String id, double manaCost, EffectDef effect, float duration, float cooldown) implements Ability {
    /**
     * What the effect changes, by stat (percent bonuses in percent), and the {@code seconds} it lasts.
     */
    @Override
    public Map<String, Double> args(StatsComponent stats) {
        var args = new HashMap<>(DescriptionArgs.of(effect.stats()).args(stats));
        args.put("seconds", (double) duration);
        return args;
    }

    @Override
    public void cast(World world, Entity caster, Vector2 target) {
        caster.getComponent(StatsComponent.class).ifPresent(stats ->
            caster.getComponent(EffectsComponent.class).ifPresent(fx -> fx.apply(stats, effect, duration)));
    }
}
