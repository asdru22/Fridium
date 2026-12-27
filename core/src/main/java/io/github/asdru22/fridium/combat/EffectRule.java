package io.github.asdru22.fridium.combat;

import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.DescriptionArgs;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

import java.util.Map;

/**
 * What an effect does beyond stats, such as hiding whoever has it: held by its
 * {@link io.github.asdru22.fridium.content.effects.EffectDef}. Server side: only
 * {@link io.github.asdru22.fridium.systems.combat.EffectRuleSystem} calls the hooks, once per tick: first those
 * of the effects that started, were renewed or ended since, then {@link #tick} of the ones running. No entity is being iterated then,
 * so a hook may spawn some. As {@link DescriptionArgs}, it gives the numbers the description of what gives its effect may
 * name; none unless it overrides {@link #args}.
 */
public interface EffectRule extends DescriptionArgs {
    @Override
    default Map<String, Double> args(StatsComponent stats) {
        return Map.of();
    }

    /**
     * {@code e} got the effect, or got it again on a new body ({@code EffectsComponent.resume}).
     */
    default void start(World world, Entity e) {
    }

    /**
     * {@code e} was given the effect again while it had it, so its time starts over.
     */
    default void renew(World world, Entity e) {
    }

    /**
     * {@code e} has the effect, {@code delta} seconds after the last call. Called between {@link #start} and
     * {@link #end}, every tick from the one it started in; not while {@code e}'s time stands still ({@link TimeStop}).
     */
    default void tick(World world, Entity e, float delta) {
    }

    /**
     * {@code e}'s effect ran out or was ended.
     */
    default void end(World world, Entity e) {
    }

    /**
     * Whether an effect started, was renewed or ended, and which hook that calls.
     */
    enum Phase {
        STARTED {
            @Override
            public void fire(EffectRule rule, World world, Entity e) {
                rule.start(world, e);
            }
        },
        RENEWED {
            @Override
            public void fire(EffectRule rule, World world, Entity e) {
                rule.renew(world, e);
            }
        },
        ENDED {
            @Override
            public void fire(EffectRule rule, World world, Entity e) {
                rule.end(world, e);
            }
        };

        public abstract void fire(EffectRule rule, World world, Entity e);
    }
}
