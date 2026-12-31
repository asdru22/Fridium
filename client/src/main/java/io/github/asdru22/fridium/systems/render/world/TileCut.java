package io.github.asdru22.fridium.systems.render.world;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.IsoView;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Cuts a flat shape on the ground, drawn {@link Iso#FEET} pixels up, down to the parts of it on one tile, so that each
 * tile's can lie at its own height. The cut follows the tile's {@link TileTop}, one part per row of its pixels. While
 * the view turns, tops are between their places and overlap, so then it follows the tile's edges on the ground.
 */
final class TileCut {
    private final IsoView view;
    private final Vector2 at = new Vector2();

    TileCut(IsoView view) {
        this.view = view;
    }

    /**
     * The parts of a triangle fan from the first corner of {@code fan}, corners in tiles as f, g pairs, that are on tile
     * ({@code tileF}, {@code tileG}): each convex, in the same form, and none if they do not overlap.
     */
    List<float[]> cut(float[] fan, int tileF, int tileG) {
        var parts = new ArrayList<float[]>();
        if (view.turning()) {
            // Tiles are centred on whole coordinates.
            for (int i = 2; i + 3 < fan.length; i += 2)
                add(parts, cut(triangle(fan, i), tileF - 0.5f, tileG - 0.5f, tileF + 0.5f, tileG + 0.5f));
            return parts;
        }
        // Both the tile and the shape on it are at the same height, so it makes no difference.
        view.toView(tileF, tileG, at);
        float middleX = Iso.screenX(at.x, at.y), middleY = Iso.screenY(at.x, at.y, 0) + TileTop.MIDDLE - Iso.FEET;
        var seen = new float[fan.length];
        for (int i = 0; i < fan.length; i += 2) {
            view.toView(fan[i], fan[i + 1], at);
            seen[i] = Iso.screenX(at.x, at.y) - middleX;
            seen[i + 1] = Iso.screenY(at.x, at.y, 0) - middleY;
        }
        for (int i = 2; i + 3 < seen.length; i += 2) {
            float left = Math.min(seen[0], Math.min(seen[i], seen[i + 2]));
            float right = Math.max(seen[0], Math.max(seen[i], seen[i + 2]));
            float bottom = Math.min(seen[1], Math.min(seen[i + 1], seen[i + 3]));
            float top = Math.max(seen[1], Math.max(seen[i + 1], seen[i + 3]));
            for (int row = -TileTop.ROWS; row <= TileTop.ROWS; row++) {
                float half = TileTop.halfWidth(row);
                if (left >= half || right <= -half || bottom >= row + 0.5f || top <= row - 0.5f) continue;
                var part = cut(triangle(seen, i), -half, row - 0.5f, half, row + 0.5f);
                for (int j = 0; j < part.length; j += 2) {
                    view.screenToWorld(part[j] + middleX, part[j + 1] + middleY, 0, at);
                    part[j] = at.x;
                    part[j + 1] = at.y;
                }
                add(parts, part);
            }
        }
        return parts;
    }

    private static void add(List<float[]> parts, float[] part) {
        if (part.length > 0) parts.add(part);
    }

    /**
     * The triangle of {@code fan} between its first corner and the ones at {@code i} and after.
     */
    private static float[] triangle(float[] fan, int i) {
        return new float[]{fan[0], fan[1], fan[i], fan[i + 1], fan[i + 2], fan[i + 3]};
    }

    /**
     * The part of the convex {@code polygon} within the rectangle from (x0, y0) to (x1, y1), empty for none.
     */
    private static float[] cut(float[] polygon, float x0, float y0, float x1, float y1) {
        var part = cut(polygon, 0, 1, x0);
        part = cut(part, 0, -1, x1);
        part = cut(part, 1, 1, y0);
        part = cut(part, 1, -1, y1);
        return part.length < 6 ? new float[0] : part;
    }

    /**
     * What is left of {@code polygon} on one side of a line: where the coordinate {@code axis}, 0 for the first of each
     * pair and 1 for the second, is above {@code edge} for a {@code side} of 1 and below it for -1.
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
