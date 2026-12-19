package io.github.asdru22.fridium.combat;

import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

/**
 * What an effect does beyond stats, such as hiding whoever has it: held by its
 * {@link io.github.asdru22.fridium.content.effects.EffectDef}. Server side: only
 * {@link io.github.asdru22.fridium.systems.combat.EffectRuleSystem} calls the hooks, once per tick, for the effects that
 * started or ended since.
 */
public interface EffectRule {
    /**
     * {@code e} got the effect, or got it again on a new body ({@code EffectsComponent.resume}).
     */
    default void start(World world, Entity e) {
    }

    /**
     * {@code e}'s effect ran out or was ended.
     */
    default void end(World world, Entity e) {
    }

    /**
     * Whether an effect started or ended, and which hook that calls.
     */
    enum Phase {
        STARTED {
            @Override
            public void fire(EffectRule rule, World world, Entity e) {
                rule.start(world, e);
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
