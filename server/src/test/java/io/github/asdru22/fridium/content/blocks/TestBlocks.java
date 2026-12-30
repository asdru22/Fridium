package io.github.asdru22.fridium.content.blocks;

import io.github.asdru22.fridium.content.blocks.behaviour.BreaksWhenCharged;
import io.github.asdru22.fridium.content.blocks.behaviour.BreaksWhenStruck;
import io.github.asdru22.fridium.content.loot.CoinDrop;
import io.github.asdru22.fridium.sprites.Sprites;

import java.util.List;

/**
 * Blocks only tests have; no level the game makes holds one.
 */
public final class TestBlocks {
    /**
     * Both a pillar and a vase, of 5 coins.
     */
    public static final BlockDef PILLAR_VASE = BlockDef.of("test_pillar_vase", Sprites.BLOCKS_WALL,
        List.of(new BreaksWhenCharged(), new BreaksWhenStruck(new CoinDrop(5, 5))));

    private TestBlocks() {
    }
}
