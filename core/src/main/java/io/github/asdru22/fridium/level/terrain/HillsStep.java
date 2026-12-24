package io.github.asdru22.fridium.level.terrain;

import io.github.asdru22.fridium.content.terrain.Hills;
import io.github.asdru22.fridium.random.Noise;
import io.github.asdru22.fridium.random.Seeds;

import java.util.ArrayDeque;

/**
 * Raises the land. {@link #raise} shapes the hills from noise; once paths have cut through them, {@link #settle} lowers
 * what is too steep to climb.
 */
final class HillsStep {
    /**
     * Share of the hills' land that reaches their full height, so more than one tile of the map does.
     */
    private static final double PEAKS = 0.15;
    /**
     * Tiles across a stretch of ledges, per tile across a hill: about one stretch a hill.
     */
    private static final double LEDGE_SIZE = 0.8;

    private HillsStep() {
    }

    static void raise(TerrainPlan plan, Hills hills, long seed) {
        if (hills.max() == 0 || hills.flat() == 1) return;
        var shape = sample(plan, Seeds.of(seed, "shape"), hills.size());
        var ledges = sample(plan, Seeds.of(seed, "ledges"), hills.size() * LEDGE_SIZE);
        double foot = plan.quantile(shape, hills.flat());
        double peak = plan.quantile(shape, 1 - (1 - hills.flat()) * PEAKS);
        double ledgesFrom = hills.ledges() == 0 ? Double.POSITIVE_INFINITY : plan.quantile(ledges, 1 - hills.ledges());
        for (int i = 0; i < plan.size(); i++) {
            if (!plan.land[i]) continue;
            plan.ledge[i] = ledges[i] >= ledgesFrom;
            if (shape[i] <= foot) continue;
            double up = Math.min(1, (shape[i] - foot) / (peak - foot)) * hills.max();
            // A hill up to 1.5 blocks still only has whole blocks where it climbs in ledges.
            plan.rise[i] = plan.ledge[i] ? (float) Math.min(Math.ceil(up), Math.floor(hills.max()))
                : (float) Math.ceil(up * 2) / 2;
        }
    }

    private static double[] sample(TerrainPlan plan, long seed, double size) {
        var noise = new Noise(seed);
        var values = new double[plan.size()];
        for (int i = 0; i < values.length; i++) values[i] = noise.at(plan.f(i) / size, plan.g(i) / size, 2);
        return values;
    }

    /**
     * Lowers the land, as little as it takes, until no tile is more than half a block above one next to it, or a whole
     * block where either climbs in ledges. Whatever is at floor height stays there.
     */
    static void settle(TerrainPlan plan) {
        var next = new ArrayDeque<Integer>();
        for (int i = 0; i < plan.size(); i++) if (plan.land[i]) next.add(i);
        while (!next.isEmpty()) {
            int tile = next.poll();
            for (int d = 0; d < 4; d++) {
                int n = plan.neighbor(tile, d);
                if (n < 0) continue;
                float most = plan.rise[tile] + (plan.ledge[tile] || plan.ledge[n] ? 1 : 0.5f);
                if (plan.ledge[n]) most = (float) Math.floor(most);
                if (plan.rise[n] <= most) continue;
                plan.rise[n] = most;
                next.add(n);
            }
        }
    }
}
