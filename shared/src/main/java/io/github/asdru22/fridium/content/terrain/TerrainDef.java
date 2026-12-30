package io.github.asdru22.fridium.content.terrain;

import io.github.asdru22.fridium.content.blocks.BlockDef;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.level.area.AreaOrder;
import io.github.asdru22.fridium.level.terrain.TerrainGenerator;

import java.util.List;

/**
 * A kind of open land to generate levels of, a long, winding strip with pockets off it: everything
 * {@link TerrainGenerator} needs beside a seed.
 *
 * @param id         name it is launched by
 * @param width      tiles across the strip, about
 * @param length     tiles from one end of the strip to the other, along its bends
 * @param pathWander how far paths stray from the shortest way, 0 for not at all
 * @param obstacles  what grows in the way, placed in order
 * @param decos      {@link BlockDef#flat flat} blocks that grow for looks, placed in order, one per tile
 */
public record TerrainDef(String id, int width, int length, Outline outline, Hills hills,
                         double pathWander, List<Scatter<ObstacleDef>> obstacles, List<Scatter<BlockDef>> decos)
    implements Terrain {
    /**
     * Tiles of land across the narrowest strip, at least.
     */
    private static final int MIN_LAND = 8;

    public TerrainDef {
        obstacles = List.copyOf(obstacles);
        decos = List.copyOf(decos);
        if (width - outline.inset() < MIN_LAND)
            throw new IllegalArgumentException("terrain " + id + " is " + (width - outline.inset()) + " tiles wide");
        if (length < 2 * width) throw new IllegalArgumentException("terrain " + id + " is no strip: " + length + " by " + width);
        for (var deco : decos) if (!deco.kind().flat())
            throw new IllegalArgumentException("terrain " + id + " grows " + deco.kind() + " for looks, which is in the way");
        if (!(pathWander >= 0)) throw new IllegalArgumentException("terrain " + id + " paths wander " + pathWander);
    }

    /**
     * Starts terrain {@code id}, by default like {@link Terrains#MEADOW} with nothing growing on it.
     */
    public static TerrainBuilder builder(String id) {
        return new TerrainBuilder(id);
    }

    @Override
    public Level level(long seed) {
        return TerrainGenerator.level(this, seed);
    }

    @Override
    public Level area(AreaOrder order, long seed) {
        return TerrainGenerator.area(this, order, seed);
    }

    /**
     * This land {@code share} as long, and as wide as before.
     */
    public TerrainDef scaled(double share) {
        return new TerrainDef(id, width, (int) Math.round(length * share), outline, hills, pathWander, obstacles, decos);
    }
}
