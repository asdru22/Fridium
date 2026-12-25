package io.github.asdru22.fridium.screens.splash;

import java.util.ArrayList;
import java.util.List;

/**
 * The lines of the asanoha (hemp leaf) pattern: a lattice of equilateral triangles, each with its middle joined to its
 * three corners. Six of these cells around one point make its star.
 */
final class Asanoha {
    /**
     * Cells of one star.
     */
    static final int CELLS = 6;

    private Asanoha() {
    }

    /**
     * The lines of the cell with corners o, a and b.
     */
    static List<Stroke> cell(float ox, float oy, float ax, float ay, float bx, float by) {
        float cx = (ox + ax + bx) / 3, cy = (oy + ay + by) / 3;
        return List.of(
            new Stroke(ox, oy, ax, ay),
            new Stroke(ax, ay, bx, by),
            new Stroke(bx, by, ox, oy),
            new Stroke(ox, oy, cx, cy),
            new Stroke(ax, ay, cx, cy),
            new Stroke(bx, by, cx, cy));
    }

    /**
     * The direction from the middle of a {@link #star} to the middle of its cell {@code index}, in radians.
     */
    static double outward(int index) {
        return Math.PI / 2 - (index + 0.5) * Math.PI / 3;
    }

    /**
     * The {@link #CELLS} cells of a star {@code radius} tall above and below its middle at (0, 0), clockwise from the
     * top.
     */
    static List<List<Stroke>> star(float radius) {
        var cells = new ArrayList<List<Stroke>>();
        for (int i = 0; i < CELLS; i++) {
            double from = Math.PI / 2 - i * Math.PI / 3, to = from - Math.PI / 3;
            cells.add(cell(0, 0, (float) Math.cos(from) * radius, (float) Math.sin(from) * radius,
                (float) Math.cos(to) * radius, (float) Math.sin(to) * radius));
        }
        return cells;
    }
}
