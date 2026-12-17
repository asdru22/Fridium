package io.github.asdru22.fridium.systems.inventory;

import io.github.asdru22.fridium.ecs.Entity;

import java.util.SplittableRandom;

/**
 * Where the random numbers of one player's loot from one chest or mob come from. A game passes rolls that come out the
 * same every time, so reloading a save never gives a chest or mob a second roll.
 */
@FunctionalInterface
public interface LootRolls {
    /**
     * Random numbers for the loot of {@code source} for the player of {@code connection}.
     */
    SplittableRandom of(Entity source, int connection);

    /**
     * Every roll from {@code rng}, as it comes.
     */
    static LootRolls shared(SplittableRandom rng) {
        return (source, connection) -> rng;
    }
}
