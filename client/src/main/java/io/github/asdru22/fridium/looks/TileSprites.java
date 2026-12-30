package io.github.asdru22.fridium.looks;

import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion;
import io.github.asdru22.fridium.content.blocks.BlockState;
import io.github.asdru22.fridium.content.blocks.Blocks;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Client side: the sprites of each {@link BlockState} of {@link Blocks}, from the {@link SpriteAtlas}.
 */
public final class TileSprites {
    private final Map<BlockState, List<AtlasRegion>> sprites = new HashMap<>();

    public TileSprites(SpriteAtlas atlas) {
        for (var block : Blocks.states()) sprites.put(block, block.look().pictures().stream().map(atlas::region).toList());
    }

    /**
     * The sprite of {@code block} where no match runs: the first of its {@link #pictures}.
     *
     * @throws IllegalArgumentException if {@code block} is not one of {@link Blocks}
     */
    public AtlasRegion sprite(BlockState block) {
        return pictures(block).getFirst();
    }

    /**
     * One sprite for each picture of {@code block}'s {@link BlockState#look look}, in the same order.
     *
     * @throws IllegalArgumentException if {@code block} is not one of {@link Blocks}
     */
    public List<AtlasRegion> pictures(BlockState block) {
        var pictures = sprites.get(block);
        if (pictures == null) throw new IllegalArgumentException("No tile sprite for " + block.id());
        return pictures;
    }
}
