package io.github.asdru22.fridium.screens.splash;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * An asanoha pattern filling a corner of the window with a stepped edge. Its cells fade in one after the other, those
 * nearest to the corner first. Its lattice has lines along the top and bottom of the window, so its cells sit in rows.
 * Positions are font pixels from the corner, towards the middle of the window.
 */
final class CornerPattern {
    /**
     * The last cell of each row, counted from the side of the window; rows from the top edge down, or the bottom up.
     */
    static final int[] TOP_RIGHT = {12, 12, 9, 6, 3, 3, 3, 0}, BOTTOM_LEFT = {13, 10, 7, 4, 4, 4, 1};
    /**
     * Share of the whole time one cell takes to fade in.
     */
    private static final float CELL = 0.35f;

    /**
     * A cell and the share of the whole time after which it starts to fade in.
     */
    private record Cell(List<Stroke> strokes, float start) {
    }

    /**
     * What draws one line, {@code visible} from 0 to 1.
     */
    interface Pen {
        void draw(Stroke stroke, float visible);
    }

    private final List<Cell> cells = new ArrayList<>();

    /**
     * @param rows the last cell of each row
     * @param half half a triangle's side
     * @param row  a triangle's height
     */
    CornerPattern(int[] rows, int half, int row) {
        float farthest = 0;
        for (int r = 0; r < rows.length; r++) farthest = Math.max(farthest, distance(r, rows[r]));
        for (int r = 0; r < rows.length; r++)
            for (int i = 0; i <= rows[r]; i++)
                cells.add(new Cell(cell(r, i, half, row), distance(r, i) / farthest * (1 - CELL)));
        // Neighbours share a line: the one that has faded in further is drawn over the other.
        cells.sort(Comparator.comparingDouble(Cell::start).reversed());
    }

    /**
     * Cell {@code i} of row {@code r}: a corner on one line of the lattice and two on the other, turn by turn.
     */
    private static List<Stroke> cell(int r, int i, int half, int row) {
        // Every second line of the lattice is moved by half a triangle.
        boolean tipOnNearLine = i % 2 == r % 2;
        int tip = tipOnNearLine ? r : r + 1, base = tipOnNearLine ? r + 1 : r;
        return Asanoha.cell(i * half, tip * row, (i - 1) * half, base * row, (i + 1) * half, base * row);
    }

    /**
     * How far from the corner a cell is, in triangle sides, about.
     */
    private static float distance(int r, int i) {
        return r + i / 2f;
    }

    /**
     * Hands {@code pen} every line that shows when {@code progress}, 0-1, of the time to fade in has passed.
     */
    void draw(float progress, Pen pen) {
        for (var cell : cells) {
            float visible = Math.clamp((progress - cell.start) / CELL, 0, 1);
            if (visible > 0) for (var stroke : cell.strokes) pen.draw(stroke, visible);
        }
    }
}
