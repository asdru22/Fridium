package io.github.asdru22.fridium.entities;

import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

/**
 * Client side: the sprite of each {@link Block}, {@code blocks/<name>} in the {@link SpriteAtlas}, the name being the
 * constant's in lower case. A new block is a new {@link Block} constant and its sprite.
 */
public final class TileSprites {
    /**
     * The kinds of block a level is drawn with.
     */
    public enum Block {
        /**
         * Dirt topped with grass: the top block of a tile.
         */
        GRASS,
        /**
         * Plain dirt: the blocks under a hill's grass.
         */
        DIRT,
        /**
         * A grass block half as tall, its top half a block lower than a full one's.
         */
        HALF_GRASS,
        /**
         * Stone brick: every block of a wall.
         */
        WALL
    }

    private final Map<Block, AtlasRegion> sprites = new EnumMap<>(Block.class);

    public TileSprites(SpriteAtlas atlas) {
        for (var block : Block.values()) sprites.put(block, atlas.region("blocks/" + block.name().toLowerCase(Locale.ROOT)));
    }

    /**
     * The sprite of {@code block}.
     *
     * @throws IllegalArgumentException if no sprite is mapped to that block
     */
    public AtlasRegion sprite(Block block) {
        var sprite = sprites.get(block);
        if (sprite == null) throw new IllegalArgumentException("No tile sprite for " + block);
        return sprite;
    }
}
