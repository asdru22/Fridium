package io.github.asdru22.fridium.content.blocks;

import io.github.asdru22.fridium.content.Registry;
import io.github.asdru22.fridium.content.blocks.BlockDef.Trait;
import io.github.asdru22.fridium.content.blocks.behaviour.BreaksWhenCharged;
import io.github.asdru22.fridium.content.blocks.behaviour.BreaksWhenStruck;
import io.github.asdru22.fridium.content.blocks.behaviour.Spikes;
import io.github.asdru22.fridium.content.loot.CoinDrop;
import io.github.asdru22.fridium.sprites.SpriteRef;
import io.github.asdru22.fridium.sprites.Sprites;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;

/**
 * Every kind of block levels are built from, in the order the creative mode offers them. Add a new one here, with its
 * sprite under {@code sprites/blocks/}. Levels hold {@link BlockState states} of them.
 */
public final class Blocks {
    /**
     * Declared before the constants: each registers itself here as {@link BlockDef#of} builds it.
     */
    static final Registry<String, BlockDef> REGISTRY = new Registry<>("block", BlockDef::id);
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
     * Grass with a dirt path leading off some of its edges, one variant for each set of them.
     */
    public static final BlockDef GRASS_PATH = BlockDef.of("grass_path", Edges.ALL);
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
     * A tuft of tall grass, only to be seen, as all blocks without height: everyone walks through it.
     */
    public static final BlockDef TALL_GRASS = plant("tall_grass", Sprites.BLOCKS_TALL_GRASS);
    /**
     * A small shrub.
     */
    public static final BlockDef SHRUB = plant("shrub", Sprites.BLOCKS_SHRUB);
    /**
     * A round bush.
     */
    public static final BlockDef BUSH = plant("bush", Sprites.BLOCKS_BUSH);
    /**
     * Stone brick: a full block, stacked up for walls. One nobody gets over has a {@link #BARRIER} on top.
     */
    public static final BlockDef WALL = BlockDef.of("wall", Sprites.BLOCKS_WALL, 1);
    /**
     * A stone pillar on a floor, under a {@link #BARRIER}: a {@link #WALL} a boss brings down by charging into it.
     */
    public static final BlockDef PILLAR = BlockDef.of("pillar", Sprites.BLOCKS_WALL,
        List.of(new BreaksWhenCharged()));
    /**
     * A clay vase with a few coins for each player, for whoever breaks it. As big as a hero, so one walks past it on its own
     * tile; until it breaks one may jump onto it, and it is in the way of arrows.
     */
    public static final BlockDef VASE = BlockDef.of("vase", Sprites.BLOCKS_VASE, BlockShape.JAR,
        List.of(new BreaksWhenStruck(new CoinDrop(1, 3))));
    /**
     * Spikes in the floor under them, which take a tenth of one's health.
     */
    public static final BlockDef SPIKES = spikes("spikes",
        new Spikes(Sprites.BLOCKS_SPIKES_UP, Sprites.BLOCKS_SPIKES_DOWN, 0.1));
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
     * A bridge, along the north and south edges of its tile or the west and east ones.
     */
    public static final BlockDef BRIDGE = BlockDef.of("bridge", Axis.BOTH);
    /**
     * An empty place in a stack, left where a block under others was taken out, so they float. Not offered by the
     * creative mode's palette, and missing from {@link #all}: nothing draws it.
     */
    public static final BlockDef AIR = BlockDef.of("air", Sprites.MISSING_BLOCK, 1, BlockShape.NONE, Trait.AIR);

    private static final List<BlockDef> PALETTE = REGISTRY.all().stream().filter(b -> !b.air()).toList();

    private Blocks() {
    }

    /**
     * What grows on top of a tile, in nobody's way.
     */
    private static BlockDef plant(String id, SpriteRef sprite) {
        return BlockDef.of(id, sprite, 0, BlockShape.NONE, Trait.SCATTERED);
    }

    /**
     * What lies on top of a tile and hurts who walks there.
     */
    private static BlockDef spikes(String id, Spikes spikes) {
        return BlockDef.of(id, spikes, 0, BlockShape.NONE, List.of(spikes));
    }

    /**
     * {@code blocks} on top of each other, bottom first, each in its {@link BlockDef#state() first} state.
     */
    public static List<BlockState> stack(BlockDef... blocks) {
        return Arrays.stream(blocks).map(BlockDef::state).toList();
    }

    /**
     * The state a saved map or the server called {@code id}, as {@link BlockState#id} writes it. The variant of a block
     * that has some must be named.
     *
     * @throws IllegalArgumentException for an unknown id
     */
    public static BlockState state(String id) {
        int open = id.indexOf('[');
        if (open < 0) return byId(id).state("");
        if (!id.endsWith("]")) throw new IllegalArgumentException("Unknown block " + id);
        return byId(id.substring(0, open)).state(id.substring(open + 1, id.length() - 1));
    }

    /**
     * The kind of block called {@code id}, without a variant.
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

    /**
     * Every state of {@link #all}.
     */
    public static List<BlockState> states() {
        return PALETTE.stream().flatMap(block -> block.states().stream()).toList();
    }
}
