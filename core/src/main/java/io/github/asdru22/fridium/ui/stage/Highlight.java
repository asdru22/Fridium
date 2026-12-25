package io.github.asdru22.fridium.ui.stage;

/**
 * Which row of a list is highlighted, by the rules of {@link ChoiceList}: the keyboard, the mouse and the wheel all move
 * the same one.
 */
final class Highlight {
    private final int count;
    private int row;

    /**
     * Over {@code count} rows, at least one, starting at {@code row} or the last one before it.
     */
    Highlight(int count, int row) {
        this.count = count;
        this.row = Math.clamp(row, 0, count - 1);
    }

    int row() {
        return row;
    }

    /**
     * Moves {@code rows} down, or up when negative, round from one end to the other.
     */
    void step(int rows) {
        row = Math.floorMod(row + rows, count);
    }

    /**
     * The mouse moved over {@code row} or pressed it. Not for a mouse at rest while rows scroll past it, which would undo
     * the arrow keys.
     */
    void point(int row) {
        this.row = row;
    }

    /**
     * The wheel left rows {@code first} to {@code last} in view: goes to the nearest of them. No row may fit whole, and
     * then {@code last} is before {@code first}.
     */
    void keepWithin(int first, int last) {
        row = Math.clamp(row, first, Math.max(first, last));
    }
}
