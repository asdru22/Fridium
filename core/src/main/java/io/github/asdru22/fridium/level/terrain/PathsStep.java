package io.github.asdru22.fridium.level.terrain;

import io.github.asdru22.fridium.random.Noise;

import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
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
    /**
     * What the cheapest path found so far from the network costs, and the state before its last, by state: a tile and
     * the way the path came onto it. Kept from path to path, as a longer network only makes some of them cheaper.
     */
    private final double[] best;
    private final int[] from;
    private final PriorityQueue<Step> open =
        new PriorityQueue<>(Comparator.comparingDouble(Step::cost).thenComparingInt(Step::state));

    private PathsStep(TerrainPlan plan, int start, double[] cost) {
        this.plan = plan;
        this.cost = cost;
        best = new double[plan.size() * WAYS];
        from = new int[best.length];
        Arrays.fill(best, Double.POSITIVE_INFINITY);
        join(start);
    }

    /**
     * Starts a network of paths at {@code start}.
     *
     * @param wander how much noise adds to the cost of a tile at most, so paths bend around it
     */
    static PathsStep from(TerrainPlan plan, int start, double wander, long seed) {
        var noise = new Noise(seed);
        var cost = new double[plan.size()];
        for (int i = 0; i < cost.length; i++)
            cost[i] = plan.wall[i] ? Double.POSITIVE_INFINITY : 1 + RISE_COST * plan.rise[i]
                + wander * (0.5 + 0.5 * noise.at(plan.f(i) / WANDER_SIZE, plan.g(i) / WANDER_SIZE, 1));
        plan.rise[start] = 0;
        return new PathsStep(plan, start, cost);
    }

    /**
     * Leads the network to each of {@code sites}, the nearest first.
     */
    void reach(Collection<Integer> sites) {
        var left = new HashSet<>(sites);
        // The search may have passed them by, on the way to sites asked for before.
        for (int site : left)
            for (int state = site * WAYS; state < (site + 1) * WAYS; state++)
                if (best[state] < Double.POSITIVE_INFINITY) open.add(new Step(best[state], state));
        while (!left.isEmpty()) left.remove(extend(left));
    }

    /**
     * Makes {@code tile} part of the network, where paths may start.
     */
    private void join(int tile) {
        int state = tile * WAYS + STANDING;
        if (best[state] == 0) return;
        best[state] = 0;
        from[state] = -1;
        open.add(new Step(0, state));
    }

    /**
     * Lays the cheapest path from the network to one of {@code goals}, and returns which.
     */
    private int extend(HashSet<Integer> goals) {
        while (!open.isEmpty()) {
            var step = open.poll();
            int state = step.state, tile = state / WAYS, way = state % WAYS;
            if (step.cost > best[state]) continue;
            if (goals.contains(tile)) {
                lay(state);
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
    private void lay(int state) {
        for (; from[state] >= 0; state = from[state]) {
            int tile = state / WAYS, way = state % WAYS, before = from[state] / WAYS;
            plan.path[before] |= 1 << way;
            plan.path[tile] |= 1 << (way + 2) % 4;
            plan.rise[tile] = 0;
            join(tile);
        }
    }

    private record Step(double cost, int state) {
    }
}
