package io.github.asdru22.fridium.content.terrain;

import io.github.asdru22.fridium.content.blocks.Blocks;

/**
 * Every obstacle terrain may grow, one constant each. A {@link TerrainDef} says how many of which.
 */
public final class Obstacles {
    /**
     * Two blocks tall, so it also stops most projectiles.
     */
    public static final ObstacleDef TREE = ObstacleDef.of(Blocks.TRUNK, Blocks.LEAVES);
    /**
     * One block tall.
     */
    public static final ObstacleDef ROCK = ObstacleDef.of(Blocks.ROCK);

    private Obstacles() {
    }
}
