package io.github.asdru22.fridium.content.blocks.behaviour;

import io.github.asdru22.fridium.ecs.Entity;

/**
 * Hears who stands on the block, or in it if it is {@link io.github.asdru22.fridium.content.blocks.BlockDef#flat flat}.
 */
public interface StoodOn extends BlockBehaviour {
    /**
     * {@code who}, a living hero or mob, has its feet on the block. Called every tick it does, while iterating.
     */
    void stoodOn(BlockContext at, Entity who);
}
