package io.github.asdru22.fridium.content.terrain;

import io.github.asdru22.fridium.content.blocks.BlockState;
import io.github.asdru22.fridium.content.blocks.Blocks;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * Every obstacle terrain may grow, one constant each. A {@link TerrainDef} says how many of which.
 */
public final class Obstacles {
    /**
     * Two to four blocks tall: one or two of trunk under one or two of leaves.
     */
    public static final ObstacleDef TREE = Obstacles::tree;
    /**
     * One block tall, always.
     */
    public static final ObstacleDef ROCK = rng -> Blocks.stack(Blocks.ROCK);
    private static final List<BlockState> LEAVES = Blocks.stack(Blocks.LEAVES, Blocks.LEAVES_LIGHT);

    private Obstacles() {
    }

    private static List<BlockState> tree(RandomGenerator rng) {
        var blocks = new ArrayList<BlockState>();
        blocks.add(Blocks.TRUNK.state());
        if (rng.nextBoolean()) blocks.add(Blocks.TRUNK_TOP.state());
        for (int i = rng.nextInt(1, 3); i > 0; i--) blocks.add(LEAVES.get(rng.nextInt(LEAVES.size())));
        return blocks;
    }
}
