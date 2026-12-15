package io.github.asdru22.fridium.content.blocks;

import io.github.asdru22.fridium.sprites.Sprites;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Every kind of block levels are built from, in the order the creative mode offers them. Add a new one here, with its
 * sprite under {@code sprites/blocks/}.
 */
public final class Blocks {
    private static final Map<String, BlockDef> BY_ID = new LinkedHashMap<>();

    /**
     * Dirt topped with grass: the top block of a tile.
     */
    public static final BlockDef GRASS = register(new BlockDef("grass", Sprites.BLOCKS_GRASS_BLOCK, 1, false));
    /**
     * Plain dirt: the blocks under a hill's grass.
     */
    public static final BlockDef DIRT = register(new BlockDef("dirt", Sprites.BLOCKS_DIRT, 1, false));
    /**
     * A grass block half as tall, for steps a hero walks up without jumping.
     */
    public static final BlockDef HALF_GRASS = register(new BlockDef("half_grass", Sprites.BLOCKS_HALF_GRASS, 0.5f, false));
    /**
     * Grass with a dirt path leading off its north and east edges, as drawn in the unturned view.
     */
    public static final BlockDef GRASS_PATH_NE = register(new BlockDef("grass_path_ne", Sprites.BLOCKS_GRASS_PATH_NE, 1, false));
    /**
     * Grass with a dirt path leading off its west and east edges, as drawn in the unturned view.
     */
    public static final BlockDef GRASS_PATH_WE = register(new BlockDef("grass_path_we", Sprites.BLOCKS_GRASS_PATH_WE, 1, false));
    /**
     * Grass with a dirt path leading off its north and south edges, as drawn in the unturned view.
     */
    public static final BlockDef GRASS_PATH_NS = register(new BlockDef("grass_path_ns", Sprites.BLOCKS_GRASS_PATH_NS, 1, false));
    /**
     * Grass with a dirt path leading off its north and west edges, as drawn in the unturned view.
     */
    public static final BlockDef GRASS_PATH_NW = register(new BlockDef("grass_path_nw", Sprites.BLOCKS_GRASS_PATH_NW, 1, false));
    /**
     * Grass with a dirt path leading off its south and east edges, as drawn in the unturned view.
     */
    public static final BlockDef GRASS_PATH_SE = register(new BlockDef("grass_path_se", Sprites.BLOCKS_GRASS_PATH_SE, 1, false));
    /**
     * Grass with a dirt path leading off its north, south and west edges, as drawn in the unturned view.
     */
    public static final BlockDef GRASS_PATH_NSW = register(new BlockDef("grass_path_nsw", Sprites.BLOCKS_GRASS_PATH_NSW, 1, false));
    /**
     * Grass with a dirt path leading off its east, south and west edges, as drawn in the unturned view.
     */
    public static final BlockDef GRASS_PATH_ESW = register(new BlockDef("grass_path_esw", Sprites.BLOCKS_GRASS_PATH_ESW, 1, false));
    /**
     * Grass with a dirt path crossing it, leading off all four edges, as drawn in the unturned view.
     */
    public static final BlockDef GRASS_PATH_CROSS = register(new BlockDef("grass_path_cross", Sprites.BLOCKS_GRASS_PATH_CROSS, 1, false));
    /**
     * Stone brick: a tile with one is a wall, whatever its height.
     */
    public static final BlockDef WALL = register(new BlockDef("wall", Sprites.BLOCKS_WALL, 1, true));
    /**
     * An invisible wall: its tile is solid at every height, like a {@link #WALL}, but only creative mode draws it.
     * Projectiles never pass it either, however high they fly.
     */
    public static final BlockDef BARRIER = register(new BlockDef("barrier", Sprites.BLOCKS_BARRIER, 1, true, true, true));

    private Blocks() {
    }

    private static BlockDef register(BlockDef def) {
        if (BY_ID.put(def.id(), def) != null) throw new IllegalStateException("Duplicate block id " + def.id());
        return def;
    }

    /**
     * The block a saved map or the server called {@code id}.
     *
     * @throws IllegalArgumentException for an unknown id
     */
    public static BlockDef byId(String id) {
        var def = BY_ID.get(id);
        if (def == null) throw new IllegalArgumentException("Unknown block " + id);
        return def;
    }

    public static Collection<BlockDef> all() {
        return Collections.unmodifiableCollection(BY_ID.values());
    }
}
