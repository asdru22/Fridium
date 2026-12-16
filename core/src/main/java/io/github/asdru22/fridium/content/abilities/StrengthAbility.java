package io.github.asdru22.fridium.content.abilities;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.abilities.Ability;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.DescriptionArgs;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

import java.util.HashMap;
import java.util.Map;

/**
 * Gives the caster {@link Effects#STRENGTH} for {@link #SECONDS}. Casting again while it lasts starts it over.
 *
 * @param id       unique, sent over the network
 * @param name     shown when cast
 * @param manaCost mana it takes
 */
public record StrengthAbility(String id, String name, double manaCost) implements Ability {
    /**
     * How long the effect lasts, in seconds.
     */
    public static final float SECONDS = 10;

    /**
     * What the effect changes, by stat ({@code damage} in percent), and the {@code seconds} it lasts.
     */
    @Override
    public Map<String, Double> args(StatsComponent stats) {
        var args = new HashMap<>(DescriptionArgs.of(Effects.STRENGTH.stats()).args(stats));
        args.put("seconds", (double) SECONDS);
        return args;
    }

    @Override
    public void cast(World world, Entity caster, Vector2 target) {
        caster.getComponent(StatsComponent.class).ifPresent(stats ->
            caster.getComponent(EffectsComponent.class).ifPresent(fx -> fx.apply(stats, Effects.STRENGTH, SECONDS)));
    }
}
