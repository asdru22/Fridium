package io.github.asdru22.fridium.level.terrain;

import io.github.asdru22.fridium.content.terrain.Outline;
import io.github.asdru22.fridium.random.Noise;

import java.util.ArrayDeque;
import java.util.Arrays;

/**
 * Decides which tiles are land: all but the outermost ring and, further in, what noise cuts off the edge. Leaves one
 * piece of land, all of it connected.
 */
final class OutlineStep {
    /**
     * Stretches the noise, which seldom gets near -1 or 1, so bays do reach the whole inset.
     */
    private static final double CONTRAST = 1.6;

    private OutlineStep() {
    }

    static void run(TerrainPlan plan, Outline outline, long seed) {
        var noise = new Noise(seed);
        for (int f = 0; f < plan.width; f++)
            for (int g = 0; g < plan.height; g++) {
                int edge = Math.min(Math.min(f, plan.width - 1 - f), Math.min(g, plan.height - 1 - g));
                double cut = Math.clamp(0.5 + CONTRAST / 2 * noise.at(f / outline.size(), g / outline.size(), 2), 0, 1);
                plan.land[plan.index(f, g)] = edge >= 1 + outline.inset() * cut;
            }
        keepLargest(plan);
    }

    /**
     * Drops every piece of land but the largest.
     */
    private static void keepLargest(TerrainPlan plan) {
        var piece = new int[plan.size()];
        int pieces = 0, largest = 0, most = 0;
        for (int start = 0; start < plan.size(); start++) {
            if (!plan.land[start] || piece[start] != 0) continue;
            int number = ++pieces, tiles = 0;
            piece[start] = number;
            var next = new ArrayDeque<>(Arrays.asList(start));
            while (!next.isEmpty()) {
                int tile = next.poll();
                tiles++;
                for (int d = 0; d < 4; d++) {
                    int n = plan.neighbor(tile, d);
                    if (n < 0 || piece[n] != 0) continue;
                    piece[n] = number;
                    next.add(n);
                }
            }
            if (tiles > most) {
                most = tiles;
                largest = number;
            }
        }
        for (int i = 0; i < plan.size(); i++) plan.land[i] &= piece[i] == largest;
    }
}
