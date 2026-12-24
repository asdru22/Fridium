package io.github.asdru22.fridium.level.terrain;

import io.github.asdru22.fridium.random.Noise;

import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.PriorityQueue;

/**
 * Lays paths from where heroes appear to every site: one network that grows to the nearest site left, each time from
 * wherever on it is nearest, so paths fork instead of running side by side. Paths go straight for a while before they
 * turn, prefer low ground, and level what they cross to floor height, so walking one never takes a jump.
 */
final class PathsStep {
    /**
     * What a tile costs a path beside 1 for its length: per block the ground rises there, and for a turn.
     */
    private static final double RISE_COST = 3, TURN_COST = 2;
    /**
     * Tiles from one place paths avoid to the next, about.
     */
    private static final double WANDER_SIZE = 7;
    /**
     * Direction of a path that has not left its first tile.
     */
    private static final int STANDING = 4, WAYS = 5;

    private final TerrainPlan plan;
    /**
     * What stepping onto each tile costs.
     */
    private final double[] cost;

    private PathsStep(TerrainPlan plan, double[] cost) {
        this.plan = plan;
        this.cost = cost;
    }

    /**
     * @param wander how much noise adds to the cost of a tile at most, so paths bend around it
     */
    static void run(TerrainPlan plan, int start, List<Integer> sites, double wander, long seed) {
        var noise = new Noise(seed);
        var cost = new double[plan.size()];
        for (int i = 0; i < cost.length; i++)
            cost[i] = 1 + RISE_COST * plan.rise[i]
                + wander * (0.5 + 0.5 * noise.at(plan.f(i) / WANDER_SIZE, plan.g(i) / WANDER_SIZE, 1));
        var paths = new PathsStep(plan, cost);
        var left = new HashSet<>(sites);
        plan.rise[start] = 0;
        while (!left.isEmpty()) left.remove(paths.extend(start, left));
    }

    /**
     * Lays the cheapest path from the network, which {@code start} is on, to one of {@code goals}, and returns which.
     */
    private int extend(int start, HashSet<Integer> goals) {
        // A state is a tile and the way the path came onto it.
        var best = new double[plan.size() * WAYS];
        var from = new int[best.length];
        Arrays.fill(best, Double.POSITIVE_INFINITY);
        var open = new PriorityQueue<Step>(Comparator.comparingDouble(Step::cost).thenComparingInt(Step::state));
        for (int i = 0; i < plan.size(); i++) {
            if (i != start && plan.path[i] == 0) continue;
            int state = i * WAYS + STANDING;
            best[state] = 0;
            from[state] = -1;
            open.add(new Step(0, state));
        }
        while (!open.isEmpty()) {
            var step = open.poll();
            int state = step.state, tile = state / WAYS, way = state % WAYS;
            if (step.cost > best[state]) continue;
            if (goals.contains(tile)) {
                lay(state, from);
                return tile;
            }
            for (int d = 0; d < 4; d++) {
                int n = plan.neighbor(tile, d);
                if (n < 0) continue;
                double total = step.cost + cost[n] + (way == STANDING || way == d ? 0 : TURN_COST);
                int to = n * WAYS + d;
                if (total >= best[to]) continue;
                best[to] = total;
                from[to] = state;
                open.add(new Step(total, to));
            }
        }
        throw new IllegalStateException("No way to a site: the land is not in one piece");
    }

    /**
     * Joins the tiles of the path that ends in {@code state}, each to the one before, and levels them.
     */
    private void lay(int state, int[] from) {
        for (; from[state] >= 0; state = from[state]) {
            int tile = state / WAYS, way = state % WAYS, before = from[state] / WAYS;
            plan.path[before] |= 1 << way;
            plan.path[tile] |= 1 << (way + 2) % 4;
            plan.rise[tile] = 0;
        }
    }

    private record Step(double cost, int state) {
    }
}
