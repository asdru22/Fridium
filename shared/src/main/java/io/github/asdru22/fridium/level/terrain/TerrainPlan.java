package io.github.asdru22.fridium.level.terrain;

import io.github.asdru22.fridium.content.blocks.BlockDef;
import io.github.asdru22.fridium.content.blocks.Edge;
import io.github.asdru22.fridium.content.terrain.ObstacleDef;

import java.util.Arrays;

/**
 * Terrain while it is being generated: what each tile is so far, by {@link #index}. Each step fills in its part and
 * reads what the ones before it did.
 */
final class TerrainPlan {
    /**
     * Offsets to the four straight neighbours, in the order of {@link Edge}: +f, -g, -f, +g. The one
     * opposite {@code d} is {@code (d + 2) % 4}.
     */
    static final int[] DF = {1, 0, -1, 0}, DG = {0, -1, 0, 1};

    final int width, height;
    /**
     * Tiles heroes may be on; the rest is the void around the land.
     */
    final boolean[] land;
    /**
     * Where each tile is by the strip's middle line: how far along the line the nearest point of it is, and how far off
     * that the tile is, in tiles.
     */
    final double[] along, off;
    /**
     * Which pocket each tile is in, from 1; 0 on the strip itself.
     */
    final int[] pocket;
    /**
     * Blocks the ground rises above the floor, a multiple of 0.5.
     */
    final float[] rise;
    /**
     * Where the ground climbs in whole blocks instead of halves.
     */
    final boolean[] ledge;
    /**
     * Edges a path leaves the tile by, one {@link Edge#bit} per direction of {@link #DF}; 0 for no path.
     */
    final int[] path;
    /**
     * Tiles where nothing may grow: around doors, camps, chests and NPCs.
     */
    final boolean[] clear;
    /**
     * Tiles with a piece of wall, for a door to lean on.
     */
    final boolean[] wall;
    final ObstacleDef[] obstacles;
    final BlockDef[] decos;

    TerrainPlan(int width, int height) {
        this.width = width;
        this.height = height;
        int n = width * height;
        land = new boolean[n];
        along = new double[n];
        off = new double[n];
        pocket = new int[n];
        rise = new float[n];
        ledge = new boolean[n];
        path = new int[n];
        clear = new boolean[n];
        wall = new boolean[n];
        obstacles = new ObstacleDef[n];
        decos = new BlockDef[n];
    }

    int size() {
        return land.length;
    }

    int index(int f, int g) {
        return g * width + f;
    }

    int f(int tile) {
        return tile % width;
    }

    int g(int tile) {
        return tile / width;
    }

    /**
     * Whether (f, g) is on the map and land.
     */
    boolean isLand(int f, int g) {
        return f >= 0 && g >= 0 && f < width && g < height && land[index(f, g)];
    }

    /**
     * The land tile next to {@code tile} in direction {@code d} of {@link #DF}, or -1 if there is none.
     */
    int neighbor(int tile, int d) {
        int f = f(tile) + DF[d], g = g(tile) + DG[d];
        return isLand(f, g) ? index(f, g) : -1;
    }

    /**
     * Whether every tile up to {@code reach} king moves from {@code tile} is land.
     */
    boolean landAround(int tile, int reach) {
        for (int df = -reach; df <= reach; df++)
            for (int dg = -reach; dg <= reach; dg++) if (!isLand(f(tile) + df, g(tile) + dg)) return false;
        return true;
    }

    /**
     * Keeps every tile up to {@code reach} king moves from {@code tile} {@link #clear}.
     */
    void keepClear(int tile, int reach) {
        for (int df = -reach; df <= reach; df++)
            for (int dg = -reach; dg <= reach; dg++) {
                int f = f(tile) + df, g = g(tile) + dg;
                if (isLand(f, g)) clear[index(f, g)] = true;
            }
    }

    /**
     * Lowers every tile up to {@code reach} king moves from {@code tile} to floor height.
     */
    void flatten(int tile, int reach) {
        for (int df = -reach; df <= reach; df++)
            for (int dg = -reach; dg <= reach; dg++) {
                int f = f(tile) + df, g = g(tile) + dg;
                if (isLand(f, g)) rise[index(f, g)] = 0;
            }
    }

    /**
     * Tiles from {@code a} to {@code b} as the crow flies.
     */
    double distance(int a, int b) {
        return Math.hypot(f(a) - f(b), g(a) - g(b));
    }

    int landTiles() {
        int count = 0;
        for (var l : land) if (l) count++;
        return count;
    }

    /**
     * The value of {@code values} that {@code share} of the land's tiles are below.
     */
    double quantile(double[] values, double share) {
        var sorted = new double[landTiles()];
        int at = 0;
        for (int i = 0; i < size(); i++) if (land[i]) sorted[at++] = values[i];
        Arrays.sort(sorted);
        return sorted[Math.min(sorted.length - 1, (int) (share * sorted.length))];
    }
}
