package io.github.asdru22.fridium.content.terrain;

import io.github.asdru22.fridium.content.blocks.BlockState;

import java.util.List;
import java.util.random.RandomGenerator;

/**
 * Something terrain grows on a full block of ground that stands in the way, such as a tree: each one may look
 * different.
 */
@FunctionalInterface
public interface ObstacleDef {
    /**
     * What stands on the ground block, bottom first, as {@code rng} has it this time.
     */
    List<BlockState> grow(RandomGenerator rng);
}
