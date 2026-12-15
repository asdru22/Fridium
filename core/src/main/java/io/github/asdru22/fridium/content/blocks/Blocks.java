package io.github.asdru22.fridium.content.blocks;

import io.github.asdru22.fridium.sprites.Sprites;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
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
    public static final BlockDef GRASS = register(new BlockDef("grass", Sprites.BLOCKS_GRASS_BLOCK, 1));
    /**
     * Plain dirt: the blocks under a hill's grass.
     */
    public static final BlockDef DIRT = register(new BlockDef("dirt", Sprites.BLOCKS_DIRT, 1));
    /**
     * A grass block half as tall, for steps a hero walks up without jumping.
     */
    public static final BlockDef HALF_GRASS = register(new BlockDef("half_grass", Sprites.BLOCKS_HALF_GRASS, 0.5f));
    /**
     * Grass with a dirt path leading off its north and east edges, as drawn in the unturned view.
     */
    public static final BlockDef GRASS_PATH_NE = register(new BlockDef("grass_path_ne", Sprites.BLOCKS_GRASS_PATH_NE, 1));
    /**
     * Grass with a dirt path leading off its west and east edges, as drawn in the unturned view.
     */
    public static final BlockDef GRASS_PATH_WE = register(new BlockDef("grass_path_we", Sprites.BLOCKS_GRASS_PATH_WE, 1));
    /**
     * Grass with a dirt path leading off its north and south edges, as drawn in the unturned view.
     */
    public static final BlockDef GRASS_PATH_NS = register(new BlockDef("grass_path_ns", Sprites.BLOCKS_GRASS_PATH_NS, 1));
    /**
     * Grass with a dirt path leading off its north and west edges, as drawn in the unturned view.
     */
    public static final BlockDef GRASS_PATH_NW = register(new BlockDef("grass_path_nw", Sprites.BLOCKS_GRASS_PATH_NW, 1));
    /**
     * Grass with a dirt path leading off its south and east edges, as drawn in the unturned view.
     */
    public static final BlockDef GRASS_PATH_SE = register(new BlockDef("grass_path_se", Sprites.BLOCKS_GRASS_PATH_SE, 1));
    /**
     * Grass with a dirt path leading off its north, south and west edges, as drawn in the unturned view.
     */
    public static final BlockDef GRASS_PATH_NSW = register(new BlockDef("grass_path_nsw", Sprites.BLOCKS_GRASS_PATH_NSW, 1));
    /**
     * Grass with a dirt path leading off its east, south and west edges, as drawn in the unturned view.
     */
    public static final BlockDef GRASS_PATH_ESW = register(new BlockDef("grass_path_esw", Sprites.BLOCKS_GRASS_PATH_ESW, 1));
    /**
     * Grass with a dirt path crossing it, leading off all four edges, as drawn in the unturned view.
     */
    public static final BlockDef GRASS_PATH_CROSS = register(new BlockDef("grass_path_cross", Sprites.BLOCKS_GRASS_PATH_CROSS, 1));
    /**
     * Stone brick: a tile with one is a wall, whatever its height.
     */
    public static final BlockDef WALL = register(new BlockDef("wall", Sprites.BLOCKS_WALL, 1).asSolid());
    /**
     * An invisible wall: its tile is solid at every height, like a {@link #WALL}, but only creative mode draws it.
     * Projectiles never pass it either, however high they fly.
     */
    public static final BlockDef BARRIER = register(new BlockDef("barrier", Sprites.BLOCKS_BARRIER, 1).asSolid().asHidden().asSealed());
    /**
     * An empty place in a stack, left where a block under others was taken out, so they float. Not offered by the
     * creative mode's palette, and missing from {@link #all}: nothing draws it.
     */

    public static final BlockDef BRIDGE_NS = register(new BlockDef("bridge_ns", Sprites.BLOCKS_BRIDGE_NS, 1).asSolid());
    public static final BlockDef BRIDGE_WE = register(new BlockDef("bridge_we", Sprites.BLOCKS_BRIDGE_WE, 1).asSolid());


    public static final BlockDef AIR = register(new BlockDef("air", Sprites.MISSING, 1).asAir());

    private static final List<BlockDef> PALETTE = BY_ID.values().stream().filter(b -> !b.air()).toList();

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

    /**
     * Every block that is drawn, in palette order: all but {@link #AIR}.
     */
    public static Collection<BlockDef> all() {
        return PALETTE;
    }
}
