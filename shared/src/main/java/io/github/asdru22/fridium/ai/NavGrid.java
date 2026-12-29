package io.github.asdru22.fridium.ai;

import com.badlogic.gdx.math.GridPoint2;
import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.physics.Collision;
import io.github.asdru22.fridium.physics.Ground;

import java.util.Arrays;
import java.util.PriorityQueue;

/**
 * The walkable tiles of the floor, for pathfinding. Tile (f, g) is the floor tile drawn at that position, so it covers
 * world positions within half a tile of (f, g): {@link #tile} rounds. Everything outside the grid is not walkable. A
 * walker goes down any step but up only steps it can climb: each query takes that height, so walkers that climb
 * differently share one grid.
 */
public final class NavGrid {
    private static final float SQRT2 = (float) Math.sqrt(2);
    /**
     * Neighbor offsets: the 4 straight ones first, then the 4 diagonals.
     */
    private static final int[] DF = {1, -1, 0, 0, 1, 1, -1, -1};
    private static final int[] DG = {0, 0, 1, -1, 1, -1, 1, -1};
    /**
     * Distance between samples when checking a straight line, in tiles.
     */
    private static final float LINE_STEP = 0.1f;
    /**
     * Tiles from a walker's position to each side kept clear along a straight line: its footprint, and a little more
     * so a corner between two samples is not missed.
     */
    private static final float LINE_RADIUS = Collision.RADIUS + LINE_STEP / 2;

    private final int width;
    private final int height;
    private final boolean[] blocked;
    /**
     * Height walkers go along on each tile, as {@link Ground#walkTop}.
     */
    private final float[] top;

    // Reused A* buffers, indexed by tile.
    private final float[] cost;
    private final int[] cameFrom;
    private final boolean[] closed;

    public NavGrid(int width, int height) {
        this.width = width;
        this.height = height;
        int n = width * height;
        blocked = new boolean[n];
        top = new float[n];
        cost = new float[n];
        cameFrom = new int[n];
        closed = new boolean[n];
    }

    /**
     * The walkable tiles of {@code level}: every tile but walls, with their tops so queries can leave out steps too
     * high to climb.
     */
    public static NavGrid of(Ground level) {
        var nav = new NavGrid(level.width(), level.height());
        for (int f = 0; f < level.width(); f++) {
            for (int g = 0; g < level.height(); g++) nav.update(level, f, g);
        }
        return nav;
    }

    /**
     * Reads tile (f, g) of {@code level}, the one this was made {@link #of}, again after it changed. Paths found before
     * are not: who follows one looks for another soon anyway
     * ({@link io.github.asdru22.fridium.systems.ai.ChaseSystem}).
     */
    public void update(Ground level, int f, int g) {
        setBlocked(f, g, level.solid(f, g));
        // Under a floating block with room, walkers go along the floor beneath it.
        setTop(f, g, level.walkTop(f, g, Collision.HEIGHT));
    }

    public static int tile(float coordinate) {
        return Ground.tile(coordinate);
    }

    /**
     * Octile distance: exact on an open 8-connected grid, so A* stays optimal.
     */
    private static float heuristic(int f, int g, GridPoint2 goal) {
        int df = Math.abs(f - goal.x);
        int dg = Math.abs(g - goal.y);
        return Math.max(df, dg) + (SQRT2 - 1) * Math.min(df, dg);
    }

    public void setBlocked(int f, int g, boolean value) {
        if (inside(f, g)) blocked[index(f, g)] = value;
    }

    public void setTop(int f, int g, float value) {
        if (inside(f, g)) top[index(f, g)] = value;
    }

    /**
     * True if a walker on tile (f, g) that climbs steps of up to {@code climb} blocks can get onto tile (nf, ng): it is
     * walkable and no higher than that. False from a tile outside the grid, which has no height to step from.
     */
    public boolean canStep(int f, int g, int nf, int ng, float climb) {
        return inside(f, g) && walkable(nf, ng) && top[index(nf, ng)] <= top[index(f, g)] + climb + Collision.EPSILON;
    }

    public boolean walkable(int f, int g) {
        return inside(f, g) && !blocked[index(f, g)];
    }

    /**
     * True if a walker gets straight from one world position to the other: its whole footprint stays on walkable tiles
     * along the line, with no step up higher than {@code climb} blocks. A line only its middle passes would have it
     * catch on corners. Once true, it stays true all along the line, so a walker following it does not change its mind.
     */
    public boolean lineOfSight(float f0, float g0, float f1, float g1, float climb) {
        float df = f1 - f0;
        float dg = g1 - g0;
        int steps = Math.max(1, (int) Math.ceil(Math.sqrt(df * df + dg * dg) / LINE_STEP));
        int f = tile(f0), g = tile(g0);
        if (!walkable(f, g)) return false;
        for (int i = 1; i <= steps; i++) {
            float t = (float) i / steps;
            float atF = f0 + df * t, atG = g0 + dg * t;
            if (!canStand(f, g, atF, atG, climb)) return false;
            f = tile(atF);
            g = tile(atG);
        }
        return true;
    }

    /**
     * True if a walker that climbs steps of up to {@code climb} blocks can stand right at (f, g) once it is on the tile
     * there: nothing beside it takes up some of its footprint's room.
     */
    public boolean roomAt(float f, float g, float climb) {
        return canStand(tile(f), tile(g), f, g, climb);
    }

    /**
     * True if a walker coming from tile (f, g) can step onto every tile its footprint covers at (atF, atG).
     */
    private boolean canStand(int f, int g, float atF, float atG, float climb) {
        for (int nf = tile(atF - LINE_RADIUS); nf <= tile(atF + LINE_RADIUS); nf++)
            for (int ng = tile(atG - LINE_RADIUS); ng <= tile(atG + LINE_RADIUS); ng++)
                if (!canStep(f, g, nf, ng, climb)) return false;
        return true;
    }

    /**
     * A* over the 8 neighbors of each tile that can be stepped onto. A diagonal step is only allowed when both straight
     * tiles beside it can be stepped onto too, so paths never cut a blocked corner or a high step. Fills {@code out} with the tiles after {@code start} up to and
     * including {@code goal}, and returns false, leaving {@code out} empty, when either end is not walkable or no
     * path exists. Only steps up of at most {@code climb} blocks are taken.
     */
    public boolean findPath(GridPoint2 start, GridPoint2 goal, float climb, Array<GridPoint2> out) {
        out.clear();
        if (!walkable(start.x, start.y) || !walkable(goal.x, goal.y)) return false;
        if (start.equals(goal)) return true;

        Arrays.fill(cost, Float.POSITIVE_INFINITY);
        Arrays.fill(closed, false);
        int startIndex = index(start.x, start.y);
        int goalIndex = index(goal.x, goal.y);
        cost[startIndex] = 0;
        cameFrom[startIndex] = -1;

        // Entries are {priority, tile}; stale entries are skipped through closed[].
        var open = new PriorityQueue<float[]>((a, b) -> Float.compare(a[0], b[0]));
        open.add(new float[]{heuristic(start.x, start.y, goal), startIndex});
        while (!open.isEmpty()) {
            int current = (int) open.poll()[1];
            if (closed[current]) continue;
            if (current == goalIndex) {
                rebuild(goalIndex, out);
                return true;
            }
            closed[current] = true;
            int f = current % width;
            int g = current / width;
            for (int i = 0; i < DF.length; i++) {
                int nf = f + DF[i];
                int ng = g + DG[i];
                if (!canStep(f, g, nf, ng, climb)) continue;
                boolean diagonal = i >= 4;
                if (diagonal && (!canStep(f, g, nf, g, climb) || !canStep(f, g, f, ng, climb))) continue;
                int neighbor = index(nf, ng);
                if (closed[neighbor]) continue;
                float newCost = cost[current] + (diagonal ? SQRT2 : 1);
                if (newCost >= cost[neighbor]) continue;
                cost[neighbor] = newCost;
                cameFrom[neighbor] = current;
                open.add(new float[]{newCost + heuristic(nf, ng, goal), neighbor});
            }
        }
        return false;
    }

    private void rebuild(int goalIndex, Array<GridPoint2> out) {
        for (int i = goalIndex; cameFrom[i] != -1; i = cameFrom[i]) out.add(new GridPoint2(i % width, i / width));
        out.reverse();
    }

    private boolean inside(int f, int g) {
        return f >= 0 && g >= 0 && f < width && g < height;
    }

    private int index(int f, int g) {
        return g * width + f;
    }
}
