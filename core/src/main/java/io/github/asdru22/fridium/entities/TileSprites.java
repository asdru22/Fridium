package io.github.asdru22.fridium.entities;

import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion;
import io.github.asdru22.fridium.content.blocks.BlockDef;
import io.github.asdru22.fridium.content.blocks.Blocks;

import java.util.HashMap;
import java.util.Map;

/**
 * Client side: the sprite of each {@link BlockDef} in {@link Blocks}, from the {@link SpriteAtlas}.
 */
public final class TileSprites {
    private final Map<BlockDef, AtlasRegion> sprites = new HashMap<>();

    public TileSprites(SpriteAtlas atlas) {
        for (var block : Blocks.all()) sprites.put(block, atlas.region(block.sprite()));
    }

    /**
     * The sprite of {@code block}.
     *
     * @throws IllegalArgumentException if {@code block} is not one of {@link Blocks}
     */
    public AtlasRegion sprite(BlockDef block) {
        var sprite = sprites.get(block);
        if (sprite == null) throw new IllegalArgumentException("No tile sprite for " + block.id());
        return sprite;
    }
}
