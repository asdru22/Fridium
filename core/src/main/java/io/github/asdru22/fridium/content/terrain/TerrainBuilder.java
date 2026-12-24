package io.github.asdru22.fridium.content.terrain;

import io.github.asdru22.fridium.content.decos.DecoDef;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.loot.LootTables;
import io.github.asdru22.fridium.level.SpawnPool;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds a {@link TerrainDef}, started by {@link TerrainDef#builder}. Every part has a default, so terrain sets only
 * what makes it different; nothing grows on it until {@link #obstacle} and {@link #deco} say so.
 */
public final class TerrainBuilder {
    private static final SpawnPool ORCS = new SpawnPool("orcs", List.of(new SpawnPool.Entry(Enemies.ORC, 1)));

    private final String id;
    private int width = 100, height = 100;
    private Outline outline = new Outline(10, 18);
    private Hills hills = new Hills(22, 0.7, 2, 0.3);
    private Sites sites = new Sites(14, 10, 2, 4, ORCS, 5, LootTables.CHEST);
    private double pathWander = 3;
    private final List<Scatter<ObstacleDef>> obstacles = new ArrayList<>();
    private final List<Scatter<DecoDef>> decos = new ArrayList<>();

    TerrainBuilder(String id) {
        this.id = id;
    }

    /**
     * Tiles along f and along g.
     */
    public TerrainBuilder size(int width, int height) {
        this.width = width;
        this.height = height;
        return this;
    }

    public TerrainBuilder outline(Outline outline) {
        this.outline = outline;
        return this;
    }

    public TerrainBuilder hills(Hills hills) {
        this.hills = hills;
        return this;
    }

    public TerrainBuilder sites(Sites sites) {
        this.sites = sites;
        return this;
    }

    /**
     * How far paths stray from the shortest way, 0 for not at all.
     */
    public TerrainBuilder pathWander(double wander) {
        pathWander = wander;
        return this;
    }

    public TerrainBuilder obstacle(Scatter<ObstacleDef> obstacle) {
        obstacles.add(obstacle);
        return this;
    }

    public TerrainBuilder deco(Scatter<DecoDef> deco) {
        decos.add(deco);
        return this;
    }

    /**
     * The terrain, not registered: for one-off terrain, as in tests.
     *
     * @throws IllegalArgumentException if its parts do not fit together, as {@link TerrainDef} checks
     */
    public TerrainDef build() {
        return new TerrainDef(id, width, height, outline, hills, sites, pathWander, obstacles, decos);
    }

    /**
     * {@link #build}, registered in {@link Terrains}: only call it for a constant there.
     */
    TerrainDef register() {
        return Terrains.REGISTRY.register(build());
    }
}
