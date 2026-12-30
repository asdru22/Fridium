package io.github.asdru22.fridium.content.blocks;

import io.github.asdru22.fridium.content.Registry;
import io.github.asdru22.fridium.content.blocks.BlockDef.Trait;
import io.github.asdru22.fridium.sprites.Sprites;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Every kind of block levels are built from, in the order the creative mode offers them. Add a new one here, with its
 * sprite under {@code sprites/blocks/}.
 */
public final class Blocks {
    /**
     * Declared before the constants: each registers itself here as {@link BlockDef#of} builds it.
     */
    static final Registry<String, BlockDef> REGISTRY = new Registry<>("block", BlockDef::id);
    /**
     * For each directional block, the block whose sprite shows it once the view turns one quarter turn
     * counterclockwise. Letters name the edges of a tile's top in the unturned view: n upper right (+f), e lower
     * right (-g), s lower left (-f), w upper left (+g); a quarter turn draws n as w, e as n, s as e and w as s.
     */
    private static final Map<BlockDef, BlockDef> TURNED = new HashMap<>();

    /**
     * Dirt topped with grass: the top block of a tile.
     */
    public static final BlockDef GRASS = BlockDef.of("grass", Sprites.BLOCKS_GRASS_BLOCK, 1);
    /**
     * Plain dirt: the blocks under a hill's grass.
     */
    public static final BlockDef DIRT = BlockDef.of("dirt", Sprites.BLOCKS_DIRT, 1);
    /**
     * A grass block half as tall, for steps a hero walks up without jumping.
     */
    public static final BlockDef HALF_GRASS = BlockDef.of("half_grass", Sprites.BLOCKS_HALF_GRASS, 0.5f);
    /**
     * Grass with a dirt path leading off its north and east edges, as drawn in the unturned view.
     */
    public static final BlockDef GRASS_PATH_NE = BlockDef.of("grass_path_ne", Sprites.BLOCKS_GRASS_PATH_NE, 1);
    /**
     * Grass with a dirt path leading off its west and east edges, as drawn in the unturned view.
     */
    public static final BlockDef GRASS_PATH_WE = BlockDef.of("grass_path_we", Sprites.BLOCKS_GRASS_PATH_WE, 1);
    /**
     * Grass with a dirt path leading off its north and south edges, as drawn in the unturned view.
     */
    public static final BlockDef GRASS_PATH_NS = BlockDef.of("grass_path_ns", Sprites.BLOCKS_GRASS_PATH_NS, 1);
    /**
     * Grass with a dirt path leading off its north and west edges, as drawn in the unturned view.
     */
    public static final BlockDef GRASS_PATH_NW = BlockDef.of("grass_path_nw", Sprites.BLOCKS_GRASS_PATH_NW, 1);
    /**
     * Grass with a dirt path leading off its south and east edges, as drawn in the unturned view.
     */
    public static final BlockDef GRASS_PATH_SE = BlockDef.of("grass_path_se", Sprites.BLOCKS_GRASS_PATH_SE, 1);
    /**
     * Grass with a dirt path leading off its south and west edges, as drawn in the unturned view.
     */
    public static final BlockDef GRASS_PATH_SW = BlockDef.of("grass_path_sw", Sprites.BLOCKS_GRASS_PATH_SW, 1);
    /**
     * Grass with a dirt path leading off its north, south and west edges, as drawn in the unturned view.
     */
    public static final BlockDef GRASS_PATH_NSW = BlockDef.of("grass_path_nsw", Sprites.BLOCKS_GRASS_PATH_NSW, 1);
    /**
     * Grass with a dirt path leading off its east, south and west edges, as drawn in the unturned view.
     */
    public static final BlockDef GRASS_PATH_ESW = BlockDef.of("grass_path_esw", Sprites.BLOCKS_GRASS_PATH_ESW, 1);
    /**
     * Grass with a dirt path leading off its north, east and south edges, as drawn in the unturned view.
     */
    public static final BlockDef GRASS_PATH_NES = BlockDef.of("grass_path_nes", Sprites.BLOCKS_GRASS_PATH_NES, 1);
    /**
     * Grass with a dirt path leading off its north, east and west edges, as drawn in the unturned view.
     */
    public static final BlockDef GRASS_PATH_NEW = BlockDef.of("grass_path_new", Sprites.BLOCKS_GRASS_PATH_NEW, 1);
    /**
     * Grass with a dirt path crossing it, leading off all four edges, as drawn in the unturned view.
     */
    public static final BlockDef GRASS_PATH_CROSS = BlockDef.of("grass_path_cross", Sprites.BLOCKS_GRASS_PATH_CROSS, 1);
    /**
     * Grass where a dirt path coming off its north edge ends, as drawn in the unturned view.
     */
    public static final BlockDef GRASS_PATH_N = BlockDef.of("grass_path_n", Sprites.BLOCKS_GRASS_PATH_N, 1);
    /**
     * Grass where a dirt path coming off its east edge ends, as drawn in the unturned view.
     */
    public static final BlockDef GRASS_PATH_E = BlockDef.of("grass_path_e", Sprites.BLOCKS_GRASS_PATH_E, 1);
    /**
     * Grass where a dirt path coming off its south edge ends, as drawn in the unturned view.
     */
    public static final BlockDef GRASS_PATH_S = BlockDef.of("grass_path_s", Sprites.BLOCKS_GRASS_PATH_S, 1);
    /**
     * Grass where a dirt path coming off its west edge ends, as drawn in the unturned view.
     */
    public static final BlockDef GRASS_PATH_W = BlockDef.of("grass_path_w", Sprites.BLOCKS_GRASS_PATH_W, 1);
    /**
     * The foot of a tree's trunk, with its roots: a post in the middle of the tile, which one walks and shoots past.
     */
    public static final BlockDef TRUNK = BlockDef.of("trunk", Sprites.BLOCKS_TRUNK, 1, BlockShape.TRUNK);
    /**
     * What a taller trunk goes on with, above its {@link #TRUNK}.
     */
    public static final BlockDef TRUNK_TOP = BlockDef.of("trunk_top", Sprites.BLOCKS_TRUNK_TOP, 1, BlockShape.TRUNK);
    /**
     * A tree's crown, on top of its trunk: heroes walk under it.
     */
    public static final BlockDef LEAVES = BlockDef.of("leaves", Sprites.BLOCKS_LEAVES, 1, Trait.SEE_THROUGH);
    /**
     * {@link #LEAVES} of a lighter green, so that not all trees look the same.
     */
    public static final BlockDef LEAVES_LIGHT = BlockDef.of("leaves_light", Sprites.BLOCKS_LEAVES_LIGHT, 1,
        Trait.SEE_THROUGH);
    /**
     * A boulder, jumped onto and over. It is drawn hardly taller than a half block, so its shape is lower than its
     * place.
     */
    public static final BlockDef ROCK = BlockDef.of("rock", Sprites.BLOCKS_ROCK, 1, BlockShape.BOULDER);
    /**
     * Stone brick: a full block, stacked up for walls. One nobody gets over has a {@link #BARRIER} on top.
     */
    public static final BlockDef WALL = BlockDef.of("wall", Sprites.BLOCKS_WALL, 1);
    /**
     * A stone pillar on a floor, under a {@link #BARRIER}: a {@link #WALL} a boss brings down by charging into it.
     */
    public static final BlockDef PILLAR = BlockDef.of("pillar", Sprites.BLOCKS_WALL, 1, Trait.BRITTLE);
    /**
     * Dark flagstones, the floor of a castle.
     */
    public static final BlockDef CASTLE_FLOOR = BlockDef.of("castle_floor", Sprites.BLOCKS_CASTLE_FLOOR, 1);
    /**
     * {@link #CASTLE_FLOOR} under red carpet, which marks the way through a castle.
     */
    public static final BlockDef CASTLE_CARPET = BlockDef.of("castle_carpet", Sprites.BLOCKS_CASTLE_CARPET, 1);
    /**
     * An invisible wall, from where it sits upward without end, for actors and projectiles. Only creative mode draws it.
     */
    public static final BlockDef BARRIER = BlockDef.of("barrier", Sprites.BLOCKS_BARRIER, 1, BlockShape.BARRIER,
        Trait.HIDDEN);
    /**
     * An empty place in a stack, left where a block under others was taken out, so they float. Not offered by the
     * creative mode's palette, and missing from {@link #all}: nothing draws it.
     */

    public static final BlockDef BRIDGE_NS = BlockDef.of("bridge_ns", Sprites.BLOCKS_BRIDGE_NS, 1);
    public static final BlockDef BRIDGE_WE = BlockDef.of("bridge_we", Sprites.BLOCKS_BRIDGE_WE, 1);

    public static final BlockDef AIR = BlockDef.of("air", Sprites.MISSING_BLOCK, 1, BlockShape.NONE, Trait.AIR);

    private static final List<BlockDef> PALETTE = REGISTRY.all().stream().filter(b -> !b.air()).toList();

    static {
        turns(GRASS_PATH_NS, GRASS_PATH_WE); // straight
        turns(GRASS_PATH_N, GRASS_PATH_W, GRASS_PATH_S, GRASS_PATH_E); // dead end
        turns(GRASS_PATH_NE, GRASS_PATH_NW, GRASS_PATH_SW, GRASS_PATH_SE); // 90 degree turn
        turns(GRASS_PATH_NSW, GRASS_PATH_ESW, GRASS_PATH_NES, GRASS_PATH_NEW); // T
        turns(BRIDGE_NS, BRIDGE_WE);
    }

    private Blocks() {
    }

    /**
     * Each of {@code looks} is drawn as the next once the view turns a quarter turn, the last as the first.
     */
    private static void turns(BlockDef... looks) {
        for (int i = 0; i < looks.length; i++) {
            if (TURNED.put(looks[i], looks[(i + 1) % looks.length]) != null)
                throw new IllegalStateException("Block " + looks[i].id() + " turns twice");
        }
    }

    /**
     * {@code block} turned {@code quarters} quarter turns, the way a view turned that far shows it: another block for a
     * directional one, like a path or a bridge, otherwise itself. The creative mode turns what it puts down with it.
     */
    public static BlockDef turned(BlockDef block, int quarters) {
        return inView(block, quarters);
    }

    /**
     * The block whose sprite shows {@code block} in a view turned {@code quarters} quarter turns counterclockwise:
     * itself unless it has a direction, like a path or a bridge. The world keeps {@code block}; only drawing changes.
     */
    public static BlockDef inView(BlockDef block, int quarters) {
        for (int i = 0; i < Math.floorMod(quarters, 4); i++) block = TURNED.getOrDefault(block, block);
        return block;
    }

    /**
     * The block a saved map or the server called {@code id}.
     *
     * @throws IllegalArgumentException for an unknown id
     */
    public static BlockDef byId(String id) {
        return REGISTRY.get(id);
    }

    /**
     * Every block that is drawn, in palette order: all but {@link #AIR}.
     */
    public static Collection<BlockDef> all() {
        return PALETTE;
    }
}
