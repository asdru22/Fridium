package io.github.asdru22.fridium.content.abilities;

import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

/**
 * Something a skill adds to {@link JudgementAbility}. Server side.
 */
public interface JudgementUpgrade extends AbilityUpgrade {
    /**
     * {@code foe} died while {@code caster}'s mark was on it, and the caster has no mark standing any more. Called by
     * {@link io.github.asdru22.fridium.systems.ability.JudgementSystem}, outside {@link World} iteration.
     */
    default void markedDied(World world, Entity caster, Entity foe) {
    }
}
