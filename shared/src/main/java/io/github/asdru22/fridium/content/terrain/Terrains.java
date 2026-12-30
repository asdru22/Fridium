package io.github.asdru22.fridium.content.terrain;

import io.github.asdru22.fridium.content.Registry;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.loot.LootTables;

import java.util.Collection;

/**
 * Every kind of terrain in the game, one constant each: play one with {@code -Dfridium.terrain=<id>}. Change the
 * numbers here to change what is generated, or add a constant for another kind.
 */
public final class Terrains {
    /**
     * Declared before the constants: each registers itself here as {@link TerrainBuilder#register} builds it.
     */
    static final Registry<String, Terrain> REGISTRY = new Registry<>("terrain", Terrain::id);

    /**
     * Open grass with a few groves, gentle hills and a rock here and there.
     */
    public static final TerrainDef MEADOW = TerrainDef.builder("meadow")
        .obstacle(new Scatter<>(Obstacles.TREE, 0.04, 0.25, 14))
        .obstacle(Scatter.even(Obstacles.ROCK, 0.015))
        .deco(new Scatter<>(Blocks.TALL_GRASS, 0.12, 0.4, 12))
        .deco(new Scatter<>(Blocks.BUSH, 0.02, 0.12, 9))
        .deco(new Scatter<>(Blocks.SHRUB, 0.02, 0.15, 7))
        .register();
    /**
     * Thick woods with clearings, nearly flat.
     */
    public static final TerrainDef FOREST = TerrainDef.builder("forest")
        .hills(new Hills(26, 0.8, 1, 0.2))
        .obstacle(new Scatter<>(Obstacles.TREE, 0.14, 0.27, 20))
        .obstacle(Scatter.even(Obstacles.ROCK, 0.008))
        .deco(new Scatter<>(Blocks.BUSH, 0.06, 0.2, 10))
        .deco(new Scatter<>(Blocks.SHRUB, 0.04, 0.15, 8))
        .deco(new Scatter<>(Blocks.TALL_GRASS, 0.08, 0.25, 12))
        .register();
    /**
     * Half the land rises, up to 3 blocks, with more ledges.
     */
    public static final TerrainDef HILLS = TerrainDef.builder("hills")
        .hills(new Hills(24, 0.45, 3, 0.4))
        .obstacle(new Scatter<>(Obstacles.TREE, 0.03, 0.2, 12))
        .obstacle(Scatter.even(Obstacles.ROCK, 0.02))
        .deco(new Scatter<>(Blocks.TALL_GRASS, 0.12, 0.35, 14))
        .deco(new Scatter<>(Blocks.SHRUB, 0.02, 0.15, 7))
        .register();
    /**
     * Fields of boulders, hardly a tree, and mostly ledges.
     */
    public static final TerrainDef ROCKY = TerrainDef.builder("rocky")
        .hills(new Hills(18, 0.65, 2, 0.8))
        .obstacle(new Scatter<>(Obstacles.ROCK, 0.07, 0.22, 12))
        .obstacle(Scatter.even(Obstacles.TREE, 0.005))
        .deco(new Scatter<>(Blocks.SHRUB, 0.03, 0.15, 9))
        .deco(new Scatter<>(Blocks.TALL_GRASS, 0.04, 0.25, 9))
        .register();

    /**
     * A castle: a way of pillared halls, marked by red carpet, from a first room to the door out in the last, with side
     * rooms off it.
     */
    public static final CastleDef CASTLE = REGISTRY.register(new CastleDef("castle",
        // Halls: how many, length, width; then the size of the last room.
        new Span(4, 5), new Span(11, 17), new Span(7, 9), new Span(11, 13),
        // Side rooms: how many, size, chance of one behind another, loops.
        new Span(4, 4), new Span(6, 9), 0.3, 2,
        // Length of the passages.
        new Span(3, 6),
        // Mobs per camp: in a hall, a side room, the last room.
        new Garrison(TerrainBuilder.ORCS, 12, new Span(2, 4), new Span(1, 3), new Span(4, 5)),
        // Vases in a hall and in a side room, chance of spikes in a side room, tiles of them.
        new Fittings(new Span(0, 2), new Span(1, 3), 1 / 3.0, new Span(3, 6)),
        LootTables.CHEST));

    private Terrains() {
    }

    /**
     * The terrain called {@code id}.
     *
     * @throws IllegalArgumentException for an unknown id
     */
    public static Terrain byId(String id) {
        return REGISTRY.get(id);
    }

    public static Collection<Terrain> all() {
        return REGISTRY.all();
    }
}
