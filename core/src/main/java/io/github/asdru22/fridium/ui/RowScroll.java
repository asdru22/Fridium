package io.github.asdru22.fridium.ui;

/**
 * Which rows of a list too long for its area show. Follows the highlighted row, and the mouse wheel.
 */
public final class RowScroll {
    private int visible = Integer.MAX_VALUE;
    private int first;
    /**
     * Wheel notches not yet worth a row, as a trackpad gives fractions.
     */
    private float notches;

    /**
     * Shows at most {@code rows} rows from now on, at least one.
     */
    public void show(int rows) {
        visible = Math.max(1, rows);
    }

    /**
     * Index of the first row shown.
     */
    public int first() {
        return first;
    }

    /**
     * How many of {@code count} rows are shown.
     */
    public int shown(int count) {
        return Math.min(visible, count);
    }

    /**
     * Moves the rows shown out of {@code count}: by {@code wheel} notches, down positive, else as far as showing row
     * {@code selected} takes. Returns the row to highlight, which the wheel keeps among those shown.
     */
    int follow(int selected, int count, float wheel) {
        int shown = shown(count), last = count - shown;
        if (last == 0) {
            first = 0;
            notches = 0;
            return selected;
        }
        notches += wheel;
        int turned = (int) notches;
        notches -= turned;
        if (turned != 0) {
            first = Math.clamp(first + turned, 0, last);
            return Math.clamp(selected, first, first + shown - 1);
        }
        first = Math.clamp(Math.clamp(first, selected - shown + 1, selected), 0, last);
        return selected;
    }
}
