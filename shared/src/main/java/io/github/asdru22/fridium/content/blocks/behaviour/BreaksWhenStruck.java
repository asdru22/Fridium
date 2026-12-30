package io.github.asdru22.fridium.content.blocks.behaviour;

import io.github.asdru22.fridium.content.loot.CoinDrop;
import io.github.asdru22.fridium.ecs.Entity;

/**
 * Any attack of a hero breaks the block, and each player finds {@code coins} where it stood.
 */
public record BreaksWhenStruck(CoinDrop coins) implements Struck {
    @Override
    public void struck(BlockContext at, Entity by) {
        if (at.breaks()) at.coins(coins);
    }
}
