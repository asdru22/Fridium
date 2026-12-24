package io.github.asdru22.fridium.content.terrain;

import io.github.asdru22.fridium.content.blocks.BlockDef;

import java.util.List;

/**
 * Something terrain grows on a full block of ground that stands in the way, such as a tree.
 *
 * @param blocks what stands on the ground block, bottom first; at least one is solid
 */
public record ObstacleDef(List<BlockDef> blocks) {
    public ObstacleDef {
        blocks = List.copyOf(blocks);
        if (blocks.stream().noneMatch(BlockDef::solid))
            throw new IllegalArgumentException("An obstacle needs a solid block, got " + blocks);
    }

    static ObstacleDef of(BlockDef... blocks) {
        return new ObstacleDef(List.of(blocks));
    }
}
