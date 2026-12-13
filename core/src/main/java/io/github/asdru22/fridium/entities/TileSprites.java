package io.github.asdru22.fridium.entities;

import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion;

import java.util.EnumMap;
import java.util.Map;

/**
 * Client side: the sprite of each {@link Block}, one cell of row {@link #ROW} of the {@link SpriteSheet}. A new block is
 * a new cell in that row, a {@link Block} constant and an entry in {@link #COLUMN}.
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

    /**
     * Sheet row holding the blocks.
     */
    private static final int ROW = 0;
    /**
     * Sheet column of each block.
     */
    private static final Map<Block, Integer> COLUMN = new EnumMap<>(Map.of(
        Block.DIRT, 0,
        Block.GRASS, 1,
        Block.HALF_GRASS, 2,
        Block.WALL, 3
    ));

    private final Map<Block, AtlasRegion> sprites = new EnumMap<>(Block.class);

    public TileSprites(SpriteSheet sheet) {
        COLUMN.forEach((block, column) -> sprites.put(block, sheet.cell(column, ROW)));
    }

    /**
     * The sprite of {@code block}.
     *
     * @throws IllegalArgumentException if no cell is mapped to that block
     */
    public AtlasRegion sprite(Block block) {
        var sprite = sprites.get(block);
        if (sprite == null) throw new IllegalArgumentException("No tile sprite for " + block);
        return sprite;
    }
}
