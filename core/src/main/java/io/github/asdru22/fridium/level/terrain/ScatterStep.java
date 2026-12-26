package io.github.asdru22.fridium.level.terrain;

import io.github.asdru22.fridium.content.terrain.ObstacleDef;
import io.github.asdru22.fridium.content.terrain.Scatter;
import io.github.asdru22.fridium.content.terrain.TerrainDef;
import io.github.asdru22.fridium.random.Noise;
import io.github.asdru22.fridium.random.Seeds;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.SplittableRandom;
import java.util.function.IntConsumer;
import java.util.function.IntPredicate;
import java.util.stream.IntStream;

/**
 * Grows obstacles and decorations, off paths and off what is kept clear, in patches as each {@link Scatter} says.
 */
final class ScatterStep {
    private ScatterStep() {
    }

    /**
     * Grows the obstacles, only on full blocks as nothing stacks on a half one, then takes out those that cut some of
     * the land off from {@code start}.
     */
    static void obstacles(TerrainPlan plan, TerrainDef terrain, int start, long seed) {
        int part = 0;
        for (var scatter : terrain.obstacles())
            grow(plan, scatter, Seeds.of(seed, "obstacle", part++),
                i -> plan.obstacles[i] == null && !plan.clear[i] && plan.rise[i] == Math.rint(plan.rise[i]),
                i -> plan.obstacles[i] = scatter.kind());
        open(plan, start);
    }

    /**
     * Grows the decorations, wherever no obstacle stands.
     */
    static void decos(TerrainPlan plan, TerrainDef terrain, long seed) {
        int part = 0;
        for (var scatter : terrain.decos())
            grow(plan, scatter, Seeds.of(seed, "deco", part++),
                i -> plan.obstacles[i] == null && plan.decos[i] == null,
                i -> plan.decos[i] = scatter.kind());
    }

    /**
     * Calls {@code put} with the tiles {@code scatter} grows on, of the land off paths that {@code free} allows.
     */
    private static void grow(TerrainPlan plan, Scatter<?> scatter, long seed, IntPredicate free, IntConsumer put) {
        var noise = new Noise(Seeds.of(seed, "patches"));
        var rng = new SplittableRandom(seed);
        var values = new double[plan.size()];
        for (int i = 0; i < values.length; i++)
            values[i] = noise.at(plan.f(i) / scatter.patch(), plan.g(i) / scatter.patch(), 2);
        // Patches are the tiles where the noise is highest, as many as it takes for the cover asked for.
        double wanted = scatter.cover() * plan.landTiles();
        var tiles = IntStream.range(0, plan.size())
            .filter(i -> plan.land[i] && plan.path[i] == 0 && !plan.wall[i] && free.test(i)).boxed()
            .sorted(Comparator.comparingDouble((Integer i) -> -values[i]).thenComparingInt(i -> i))
            .limit(Math.round(wanted / scatter.density())).toList();
        for (int tile : tiles) if (rng.nextDouble() < wanted / tiles.size()) put.accept(tile);
    }

    /**
     * Takes out as few obstacles as it can so every open tile is reached from {@code start}: walks the land with
     * obstacles costing 1 and the rest nothing, then clears the way to each tile it only reached through one.
     */
    private static void open(TerrainPlan plan, int start) {
        var through = new int[plan.size()];
        var from = new int[plan.size()];
        Arrays.fill(through, Integer.MAX_VALUE);
        through[start] = 0;
        from[start] = -1;
        var next = new ArrayDeque<>(List.of(start));
        while (!next.isEmpty()) {
            int tile = next.poll();
            for (int d = 0; d < 4; d++) {
                int n = plan.neighbor(tile, d);
                if (n < 0 || plan.wall[n]) continue;
                int cost = through[tile] + (blocked(plan.obstacles[n]) ? 1 : 0);
                if (cost >= through[n]) continue;
                through[n] = cost;
                from[n] = tile;
                if (cost == through[tile]) next.addFirst(n);
                else next.addLast(n);
            }
        }
        var opened = new boolean[plan.size()];
        for (int i = 0; i < plan.size(); i++) {
            if (!plan.land[i] || plan.wall[i] || blocked(plan.obstacles[i])) continue;
            for (int tile = i; tile >= 0 && !opened[tile]; tile = from[tile]) {
                opened[tile] = true;
                plan.obstacles[tile] = null;
            }
        }
    }

    private static boolean blocked(ObstacleDef obstacle) {
        return obstacle != null;
    }
}
