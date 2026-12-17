package io.github.asdru22.fridium.systems.inventory;

import io.github.asdru22.fridium.ecs.Entity;

import java.util.SplittableRandom;

/**
 * Where the random numbers of one player's loot from one chest come from. A game passes rolls that come out the same
 * every time for that chest and player.
 */
@FunctionalInterface
public interface LootRolls {
    /**
     * Random numbers for the loot of {@code chest} for the player of {@code connection}.
     */
    SplittableRandom of(Entity chest, int connection);

    /**
     * Every roll from {@code rng}, as it comes.
     */
    static LootRolls shared(SplittableRandom rng) {
        return (chest, connection) -> rng;
    }
}
