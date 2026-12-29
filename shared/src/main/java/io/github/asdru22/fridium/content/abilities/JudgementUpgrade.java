package io.github.asdru22.fridium.content.abilities;

import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

/**
 * Something a skill adds to {@link JudgementAbility}. Server side.
 */
public interface JudgementUpgrade extends AbilityUpgrade {
    /**
     * {@code caster} just marked {@code foe}, for {@link JudgementAbility#SECONDS}; again if it was marked already.
     */
    default void marked(Entity caster, Entity foe) {
    }

    /**
     * {@code caster}'s mark left {@code foe} early, for another foe. Not called for a mark that runs out.
     */
    default void unmarked(Entity caster, Entity foe) {
    }

    /**
     * {@code foe} died while {@code caster}'s mark was on it, and the caster has no mark standing any more. Called by
     * {@link io.github.asdru22.fridium.systems.ability.JudgementSystem}, outside {@link World} iteration.
     */
    default void markedDied(World world, Entity caster, Entity foe) {
    }
}
