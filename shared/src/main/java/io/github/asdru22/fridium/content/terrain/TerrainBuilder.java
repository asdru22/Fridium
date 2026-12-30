package io.github.asdru22.fridium.content.terrain;

import io.github.asdru22.fridium.content.blocks.BlockDef;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.level.SpawnPool;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds a {@link TerrainDef}, started by {@link TerrainDef#builder}. Every part has a default, so terrain sets only
 * what makes it different; nothing grows on it until {@link #obstacle} and {@link #deco} say so.
 */
public final class TerrainBuilder {
    static final SpawnPool ORCS = new SpawnPool("orcs", List.of(new SpawnPool.Entry(Enemies.ORC, 1)));

    private final String id;
    private int width = 20, length = 100;
    private Outline outline = new Outline(4, 9);
    private Hills hills = new Hills(22, 0.7, 2, 0.3);
    private double pathWander = 3;
    private final List<Scatter<ObstacleDef>> obstacles = new ArrayList<>();
    private final List<Scatter<BlockDef>> decos = new ArrayList<>();

    TerrainBuilder(String id) {
        this.id = id;
    }

    /**
     * Tiles across the strip and from one end to the other.
     */
    public TerrainBuilder size(int width, int length) {
        this.width = width;
        this.length = length;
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

    /**
     * A {@link BlockDef#flat flat} block to grow, for looks.
     */
    public TerrainBuilder deco(Scatter<BlockDef> deco) {
        decos.add(deco);
        return this;
    }

    /**
     * The terrain, not registered: for one-off terrain, as in tests.
     *
     * @throws IllegalArgumentException if its parts do not fit together, as {@link TerrainDef} checks
     */
    public TerrainDef build() {
        return new TerrainDef(id, width, length, outline, hills, pathWander, obstacles, decos);
    }

    /**
     * {@link #build}, registered in {@link Terrains}: only call it for a constant there.
     */
    TerrainDef register() {
        return Terrains.REGISTRY.register(build());
    }
}
