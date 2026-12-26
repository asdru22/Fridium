package io.github.asdru22.fridium.content.terrain;

import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.content.decos.DecoDef;
import io.github.asdru22.fridium.level.area.AreaOrder;
import io.github.asdru22.fridium.level.area.BigArea;
import io.github.asdru22.fridium.level.terrain.TerrainGenerator;

import java.util.List;

/**
 * A kind of open land to generate levels of: everything
 * {@link TerrainGenerator} needs beside a seed.
 *
 * @param id         name it is launched by
 * @param width      tiles along f, bounds included
 * @param height     tiles along g, bounds included
 * @param pathWander how far paths stray from the shortest way, 0 for not at all
 * @param obstacles  what grows in the way, placed in order
 * @param decos      what grows for looks, placed in order, one per tile
 */
public record TerrainDef(String id, int width, int height, Outline outline, Hills hills, Sites sites,
                         double pathWander, List<Scatter<ObstacleDef>> obstacles, List<Scatter<DecoDef>> decos)
    implements Terrain {
    /**
     * Tiles of land across the narrowest map, at least.
     */
    private static final int MIN_LAND = 8;

    public TerrainDef {
        obstacles = List.copyOf(obstacles);
        decos = List.copyOf(decos);
        // The outermost tiles are never land.
        int land = Math.min(width, height) - 2 * (outline.inset() + 1);
        if (land < MIN_LAND)
            throw new IllegalArgumentException("terrain " + id + " has " + land + " tiles inside its outline");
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
    public BigArea area(AreaOrder order, long seed) {
        return TerrainGenerator.area(this, order, seed);
    }

    /**
     * This land {@code share} as wide and as high, its edge as much less uneven. Hills and patches stay as big.
     */
    public TerrainDef scaled(double share) {
        return new TerrainDef(id, (int) Math.round(width * share), (int) Math.round(height * share),
            new Outline((int) Math.round(outline.inset() * share), outline.size()), hills, sites, pathWander, obstacles,
            decos);
    }
}
