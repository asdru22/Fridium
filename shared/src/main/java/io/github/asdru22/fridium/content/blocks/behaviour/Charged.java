package io.github.asdru22.fridium.content.blocks.behaviour;

import io.github.asdru22.fridium.ecs.Entity;

/**
 * Hears the mob whose {@link io.github.asdru22.fridium.combat.Rush} the block ended.
 */
public interface Charged extends BlockBehaviour {
    /**
     * {@code by} ran into the block. Returns whether that broke it, which may stun the mob.
     */
    boolean charged(BlockContext at, Entity by);
}
