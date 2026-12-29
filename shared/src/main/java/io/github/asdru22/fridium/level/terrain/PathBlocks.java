package io.github.asdru22.fridium.level.terrain;

import io.github.asdru22.fridium.content.blocks.BlockDef;

import static io.github.asdru22.fridium.content.blocks.Blocks.*;

/**
 * The path block for each set of edges a path leaves its tile by: bit 0 for +f (n in the blocks' names), 1 for -g (e),
 * 2 for -f (s) and 3 for +g (w), as {@link TerrainPlan#DF} counts directions.
 */
final class PathBlocks {
    private static final BlockDef[] BY_EDGES = {
        GRASS, GRASS_PATH_N, GRASS_PATH_E, GRASS_PATH_NE,
        GRASS_PATH_S, GRASS_PATH_NS, GRASS_PATH_SE, GRASS_PATH_NES,
        GRASS_PATH_W, GRASS_PATH_NW, GRASS_PATH_WE, GRASS_PATH_NEW,
        GRASS_PATH_SW, GRASS_PATH_NSW, GRASS_PATH_ESW, GRASS_PATH_CROSS};

    private PathBlocks() {
    }

    /**
     * Plain grass for no edges.
     */
    static BlockDef of(int edges) {
        return BY_EDGES[edges];
    }
}
