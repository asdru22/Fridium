package io.github.asdru22.fridium.looks;

import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion;
import io.github.asdru22.fridium.content.blocks.BlockState;
import io.github.asdru22.fridium.content.blocks.Blocks;

import java.util.HashMap;
import java.util.Map;

/**
 * Client side: the sprite of each {@link BlockState} of {@link Blocks}, from the {@link SpriteAtlas}.
 */
public final class TileSprites {
    private final Map<BlockState, AtlasRegion> sprites = new HashMap<>();

    public TileSprites(SpriteAtlas atlas) {
        for (var block : Blocks.states()) sprites.put(block, atlas.region(block.sprite()));
    }

    /**
     * The sprite of {@code block}.
     *
     * @throws IllegalArgumentException if {@code block} is not one of {@link Blocks}
     */
    public AtlasRegion sprite(BlockState block) {
        var sprite = sprites.get(block);
        if (sprite == null) throw new IllegalArgumentException("No tile sprite for " + block.id());
        return sprite;
    }
}
