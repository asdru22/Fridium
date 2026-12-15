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
    public static final BlockDef GRASS = register(new BlockDef("grass", Sprites.BLOCKS_GRASS, 1, false));
    /**
     * Plain dirt: the blocks under a hill's grass.
     */
    public static final BlockDef DIRT = register(new BlockDef("dirt", Sprites.BLOCKS_DIRT, 1, false));
    /**
     * A grass block half as tall, for steps a hero walks up without jumping.
     */
    public static final BlockDef HALF_GRASS = register(new BlockDef("half_grass", Sprites.BLOCKS_HALF_GRASS, 0.5f, false));
    /**
     * Stone brick: a tile with one is a wall, whatever its height.
     */
    public static final BlockDef WALL = register(new BlockDef("wall", Sprites.BLOCKS_WALL, 1, true));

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
