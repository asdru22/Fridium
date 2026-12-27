package io.github.asdru22.fridium.content.enemies;

import io.github.asdru22.fridium.ecs.Entity;

/**
 * Something a kind of enemy does on top of its strike: only against a party of two or more, unless it is one for a
 * {@link #alone lone} player too or the enemy is a boss, which always does. One class per kind of ability, set on an {@link EnemyDef}; {@link io.github.asdru22.fridium.entities.EnemySpawner} gives it to the mob.
 */
public interface MobAbility {
    /**
     * Server side: gives {@code mob}, just spawned, the components and perks that make this ability work.
     */
    void give(Entity mob);

    /**
     * Whether mobs do this against a single player too: one player must then have an answer to it.
     */
    default boolean alone() {
        return false;
    }
}
