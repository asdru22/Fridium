package io.github.asdru22.fridium.systems.render.world;

import java.util.Arrays;

/**
 * Cuts a flat shape on the ground down to the part of it on one tile, so each part can lie at its own tile's height.
 */
final class TileCut {
    private TileCut() {
    }

    /**
     * The part of the convex {@code polygon}, corners in tiles as f, g pairs, that lies on tile ({@code tileF},
     * {@code tileG}): convex too, and empty if they do not overlap.
     */
    static float[] cut(float[] polygon, int tileF, int tileG) {
        // Tiles are centred on whole coordinates.
        var part = cut(polygon, 0, 1, tileF - 0.5f);
        part = cut(part, 0, -1, tileF + 0.5f);
        part = cut(part, 1, 1, tileG - 0.5f);
        part = cut(part, 1, -1, tileG + 0.5f);
        return part.length < 6 ? new float[0] : part;
    }

    /**
     * What is left of {@code polygon} on one side of a tile's edge: where the coordinate {@code axis}, 0 for f and 1 for
     * g, is above {@code edge} for a {@code side} of 1 and below it for -1.
     */
    private static float[] cut(float[] polygon, int axis, int side, float edge) {
        // Cutting a convex shape along a line adds one corner at most.
        var kept = new float[polygon.length + 2];
        int n = 0;
        for (int i = 0; i < polygon.length; i += 2) {
            int j = (i + 2) % polygon.length;
            float here = side * (polygon[i + axis] - edge), there = side * (polygon[j + axis] - edge);
            if (here >= 0) {
                kept[n++] = polygon[i];
                kept[n++] = polygon[i + 1];
            }
            if (here > 0 && there < 0 || here < 0 && there > 0) {
                float share = here / (here - there);
                kept[n++] = polygon[i] + (polygon[j] - polygon[i]) * share;
                kept[n++] = polygon[i + 1] + (polygon[j + 1] - polygon[i + 1]) * share;
            }
        }
        return Arrays.copyOf(kept, n);
    }
}
