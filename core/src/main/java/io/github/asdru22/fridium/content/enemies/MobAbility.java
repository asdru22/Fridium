package io.github.asdru22.fridium.content.enemies;

import io.github.asdru22.fridium.ecs.Entity;

/**
 * Something a kind of enemy does only against a party of two or more, on top of its strike. One class per kind of
 * ability, set on an {@link EnemyDef}; {@link io.github.asdru22.fridium.entities.EnemySpawner} gives it to the mob.
 */
public interface MobAbility {
    /**
     * Server side: gives {@code mob}, just spawned, the components and perks that make this ability work.
     */
    void give(Entity mob);
}
