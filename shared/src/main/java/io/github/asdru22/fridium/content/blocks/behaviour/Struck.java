package io.github.asdru22.fridium.content.blocks.behaviour;

import io.github.asdru22.fridium.ecs.Entity;

/**
 * Hears the attacks that hit the block: a hero's own, of any kind, but not those of its pets and totems, nor a mob's.
 */
public interface Struck extends BlockBehaviour {
    /**
     * An attack of the hero {@code by} hit the block. Called while iterating.
     */
    void struck(BlockContext at, Entity by);
}
