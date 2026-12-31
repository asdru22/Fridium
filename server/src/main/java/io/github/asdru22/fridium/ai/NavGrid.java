package io.github.asdru22.fridium.ai;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.physics.Collision;
import io.github.asdru22.fridium.physics.Ground;
import io.github.asdru22.fridium.physics.Hitbox;

import java.util.Arrays;
import java.util.PriorityQueue;

/**
 * Where walkers fit on a {@link Ground}, for pathfinding: a grid of points half a tile apart, one in the middle of every
 * tile and one on every edge and corner between two, so that a way beside a trunk is a point like any other. A point is
 * open if {@link Collision} has an actor fit there, at the height it would stand at. A walker goes down any step but up
 * only steps it can climb: each query takes that height, so walkers that climb differently share one grid. Those of
 * another size do not: {@link NavGrids} has one for each.
 */
public final class NavGrid {
    /**
     * Points along a tile.
     */
    private static final int PER_TILE = 2;
    private static final float SQRT2 = (float) Math.sqrt(2);
    /**
     * Neighbor offsets: the 4 straight ones first, then the 4 diagonals.
     */
    private static final int[] DI = {1, -1, 0, 0, 1, 1, -1, -1};
    private static final int[] DJ = {0, 0, 1, -1, 1, -1, 1, -1};
    /**
     * Points around the one nearest to a place that are looked at for one that is open: those a tile away.
     */
    private static final int NEAR = PER_TILE;
    /**
     * Distance between samples when checking a straight line, in tiles.
     */
    private static final float LINE_STEP = 0.1f;

    private final Ground level;
    private final Hitbox body;
    /**
     * What is kept clear along a straight line: the walker, and a little around it so a corner between two samples is
     * not missed.
     */
    private final Hitbox wider;
    /**
     * Points from the middle of a tile to the farthest where a walker's footprint may touch it.
     */
    private final int touching;
    private final int width;
    private final int height;
    /**
     * Height a walker stands at on each point, as {@link Collision#stand}; NaN where none fits.
     */
    private final float[] top;
    /**
     * Height of the lowest block over a walker on each point.
     */
    private final float[] ceiling;

    // Reused A* buffers, indexed by point.
    private final float[] cost;
    private final int[] cameFrom;
    private final boolean[] closed;

    private NavGrid(Ground level, Hitbox body) {
        this.level = level;
        this.body = body;
        wider = new Hitbox(body.radius() + LINE_STEP / 2, body.height());
        touching = (int) Math.ceil(PER_TILE * (0.5f + body.radius())) - 1;
        width = PER_TILE * (level.width() - 1) + 1;
        height = PER_TILE * (level.height() - 1) + 1;
        int n = width * height;
        top = new float[n];
        ceiling = new float[n];
        cost = new float[n];
        cameFrom = new int[n];
        closed = new boolean[n];
    }

    /**
     * The points of {@code level} for walkers of {@code body}. It it goes on asking: tell it of every tile that changes ({@link #update}).
     */
    public static NavGrid of(Ground level, Hitbox body) {
        var nav = new NavGrid(level, body);
        for (int i = 0; i < nav.width; i++) for (int j = 0; j < nav.height; j++) nav.read(i, j);
        return nav;
    }

    /**
     * Reads what tile (f, g) of the level is like again after it changed: every point where a walker's footprint
     * touches it. Paths found before are not: who follows one looks for another soon anyway
     * ({@link io.github.asdru22.fridium.systems.ai.ChaseSystem}).
     */
    public void update(int f, int g) {
        for (int i = PER_TILE * f - touching; i <= PER_TILE * f + touching; i++)
            for (int j = PER_TILE * g - touching; j <= PER_TILE * g + touching; j++) if (inside(i, j)) read(i, j);
    }

    private void read(int i, int j) {
        float f = at(i), g = at(j), stand = Collision.stand(level, body, f, g);
        top[index(i, j)] = stand;
        ceiling[index(i, j)] = Float.isNaN(stand) ? stand : Collision.headroom(level, body, f, g, stand);
    }

    /**
     * The tile a world coordinate is on.
     */
    public static int tile(float coordinate) {
        return Ground.tile(coordinate);
    }

    /**
     * The point nearest to a world coordinate, and the world coordinate of a point.
     */
    private static int point(float coordinate) {
        return Math.round(coordinate * PER_TILE);
    }

    private static float at(int point) {
        return (float) point / PER_TILE;
    }

    /**
     * Height a walker stands at on the point nearest to (f, g); NaN if none fits there, and outside the grid.
     */
    public float height(float f, float g) {
        int i = point(f), j = point(g);
        return inside(i, j) ? top[index(i, j)] : Float.NaN;
    }

    /**
     * Whether a walker that climbs steps of up to {@code climb} blocks gets from the point nearest to (f, g) onto the
     * one nearest to (nf, ng), which is beside it.
     */
    public boolean canStep(float f, float g, float nf, float ng, float climb) {
        return canStep(point(f), point(g), point(nf), point(ng), climb);
    }

    /**
     * True if a walker on point (i, j) that climbs steps of up to {@code climb} blocks can get onto the point (ni, nj)
     * beside it: both are open, that one is no higher than that, and nothing hangs too low over either while it is
     * still, or already, on the higher one.
     */
    private boolean canStep(int i, int j, int ni, int nj, float climb) {
        if (!inside(i, j) || !inside(ni, nj)) return false;
        int from = index(i, j), to = index(ni, nj);
        // False for NaN too, where no walker fits.
        if (!(top[to] <= top[from] + climb + Collision.EPSILON)) return false;
        return top[from] == top[to] || Math.max(top[from], top[to]) + body.height()
            <= Math.min(ceiling[from], ceiling[to]) + Collision.EPSILON;
    }

    /**
     * True if a walker gets straight from {@code from}, its feet, to (f1, g1): its whole footprint has a floor and room
     * all along the line, with no step up higher than {@code climb} blocks. A line only its middle passes would have it
     * catch on corners. Once true, it stays true all along the line, so a walker following it does not change its mind.
     */
    public boolean lineOfSight(Vector3 from, float f1, float g1, float climb) {
        float df = f1 - from.x;
        float dg = g1 - from.y;
        int steps = Math.max(1, (int) Math.ceil(Math.sqrt(df * df + dg * dg) / LINE_STEP));
        float h = Collision.ground(level, body, from.x, from.y, from.z);
        for (int i = 1; i <= steps; i++) {
            float t = (float) i / steps;
            float f = from.x + df * t, g = from.y + dg * t;
            if (Float.isNaN(Collision.step(level, wider, f, g, h, climb))) return false;
            // What only the wider body touches does not carry it: it falls off a ledge as soon as its footprint is over.
            h = Collision.step(level, body, f, g, h, climb);
        }
        return true;
    }

    /**
     * True if a walker that climbs steps of up to {@code climb} blocks can stand right at (f, g) and get there from the
     * points around it: nothing beside it takes up some of its footprint's room, and it is not on top of something it
     * cannot get up, such as a tree.
     */
    public boolean roomAt(float f, float g, float climb) {
        float lowest = Float.POSITIVE_INFINITY;
        int i0 = (int) Math.floor(f * PER_TILE), j0 = (int) Math.floor(g * PER_TILE);
        for (int i = i0; i <= i0 + 1; i++)
            for (int j = j0; j <= j0 + 1; j++)
                if (inside(i, j) && top[index(i, j)] < lowest) lowest = top[index(i, j)];
        return lowest != Float.POSITIVE_INFINITY
            && !Float.isNaN(Collision.step(level, wider, f, g, lowest, climb));
    }

    /**
     * Octile distance: exact on an open 8-connected grid, so A* stays optimal.
     */
    private static float heuristic(int i, int j, int goalI, int goalJ) {
        int di = Math.abs(i - goalI);
        int dj = Math.abs(j - goalJ);
        return Math.max(di, dj) + (SQRT2 - 1) * Math.min(di, dj);
    }

    /**
     * The open point nearest to the feet {@code pos}, height counted too, of those within a tile that are not over its
     * head; -1 if there is none. Someone right beside a trunk or a wall is so never taken to be on top of it.
     */
    private int nearest(Vector3 pos) {
        int i0 = point(pos.x), j0 = point(pos.y), nearest = -1;
        float least = Float.POSITIVE_INFINITY;
        for (int i = i0 - NEAR; i <= i0 + NEAR; i++) {
            for (int j = j0 - NEAR; j <= j0 + NEAR; j++) {
                if (!inside(i, j)) continue;
                float h = top[index(i, j)];
                if (!(h <= pos.z + Collision.STEP_UP + Collision.EPSILON)) continue;
                float distance = pos.dst2(at(i), at(j), h);
                if (distance >= least) continue;
                least = distance;
                nearest = index(i, j);
            }
        }
        return nearest;
    }

    /**
     * A* over the 8 neighbors of each point that can be stepped onto, from the open point nearest to the feet
     * {@code start} to the one nearest to {@code goal}. A diagonal step is only allowed when it can be taken by
     * way of both straight points beside it too, so paths never cut a blocked corner or a high step. Fills {@code out} with the points
     * to walk through, both ends included, and returns false, leaving {@code out} empty, when nobody fits near either
     * end or no path exists. Only steps up of at most {@code climb} blocks are taken.
     */
    public boolean findPath(Vector3 start, Vector3 goal, float climb, Array<Vector2> out) {
        out.clear();
        int first = nearest(start), last = nearest(goal);
        if (first < 0 || last < 0) return false;
        int goalI = last % width, goalJ = last / width;

        Arrays.fill(cost, Float.POSITIVE_INFINITY);
        Arrays.fill(closed, false);
        cost[first] = 0;
        cameFrom[first] = -1;

        // Entries are {priority, point}; stale entries are skipped through closed[].
        var open = new PriorityQueue<float[]>((a, b) -> Float.compare(a[0], b[0]));
        open.add(new float[]{heuristic(first % width, first / width, goalI, goalJ), first});
        while (!open.isEmpty()) {
            int current = (int) open.poll()[1];
            if (closed[current]) continue;
            if (current == last) {
                rebuild(last, out);
                return true;
            }
            closed[current] = true;
            int i = current % width;
            int j = current / width;
            for (int d = 0; d < DI.length; d++) {
                int ni = i + DI[d];
                int nj = j + DJ[d];
                if (!canStep(i, j, ni, nj, climb)) continue;
                boolean diagonal = d >= 4;
                if (diagonal && !(canStep(i, j, ni, j, climb) && canStep(ni, j, ni, nj, climb)
                    && canStep(i, j, i, nj, climb) && canStep(i, nj, ni, nj, climb))) continue;
                int neighbor = index(ni, nj);
                if (closed[neighbor]) continue;
                float newCost = cost[current] + (diagonal ? SQRT2 : 1);
                if (newCost >= cost[neighbor]) continue;
                cost[neighbor] = newCost;
                cameFrom[neighbor] = current;
                open.add(new float[]{newCost + heuristic(ni, nj, goalI, goalJ), neighbor});
            }
        }
        return false;
    }

    private void rebuild(int goal, Array<Vector2> out) {
        for (int i = goal; i != -1; i = cameFrom[i]) out.add(new Vector2(at(i % width), at(i / width)));
        out.reverse();
    }

    private boolean inside(int i, int j) {
        return i >= 0 && j >= 0 && i < width && j < height;
    }

    private int index(int i, int j) {
        return j * width + i;
    }
}
