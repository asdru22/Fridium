package io.github.asdru22.fridium.systems.render.world;

import io.github.asdru22.fridium.physics.Ground;

import java.util.ArrayList;
import java.util.List;

/**
 * The part of a straight line on the floor that lies on one tile, ({@code tileF}, {@code tileG}): from (f0, g0) to
 * (f1, g1), in tiles.
 */
record TileLine(int tileF, int tileG, float f0, float g0, float f1, float g1) {
    /**
     * The line from (f0, g0) to (f1, g1) cut at every tile edge it crosses, in order; none if it has no length.
     */
    static List<TileLine> split(float f0, float g0, float f1, float g1) {
        float df = f1 - f0, dg = g1 - g0;
        var cuts = new ArrayList<Float>();
        cuts.add(0f);
        addCuts(cuts, f0, df);
        addCuts(cuts, g0, dg);
        cuts.add(1f);
        cuts.sort(null);
        var pieces = new ArrayList<TileLine>();
        for (int i = 1; i < cuts.size(); i++) {
            float a = cuts.get(i - 1), b = cuts.get(i), middle = (a + b) / 2;
            // Crossing a corner cuts twice at the same spot.
            if (b <= a) continue;
            pieces.add(new TileLine(Ground.tile(f0 + df * middle), Ground.tile(g0 + dg * middle),
                f0 + df * a, g0 + dg * a, f0 + df * b, g0 + dg * b));
        }
        return df == 0 && dg == 0 ? List.of() : pieces;
    }

    /**
     * Adds how far along the line, from 0 to 1, it crosses each tile edge on one axis: tiles are centred on whole
     * coordinates, so their edges are at the halves.
     */
    private static void addCuts(List<Float> cuts, float from, float length) {
        float low = Math.min(from, from + length), high = Math.max(from, from + length);
        for (float edge = (float) Math.floor(low) + 0.5f; edge < high; edge++) {
            if (edge > low) cuts.add((edge - from) / length);
        }
    }
}
