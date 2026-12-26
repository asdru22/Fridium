package io.github.asdru22.fridium.ui.stage;

/**
 * Where the rows of a {@link ChoiceList} stand: columns side by side, numbered one column after the other, then the rows
 * under them, side by side. A list without columns is all the latter, one under the other.
 */
final class RowGroups {
    private final int[] columns;
    private final int count;

    /**
     * {@code count} rows in all, the first of them in {@code columns}, which holds how many each column has.
     */
    RowGroups(int count, int... columns) {
        this.count = count;
        this.columns = columns;
    }

    /**
     * The first row of the column {@code row} is in, or of the rows under the columns.
     */
    int first(int row) {
        int first = 0;
        for (int size : columns) {
            if (row < first + size) return first;
            first += size;
        }
        return first;
    }

    /**
     * The last row of the column {@code row} is in, or of the rows under the columns.
     */
    int last(int row) {
        int first = 0;
        for (int size : columns) {
            first += size;
            if (row < first) return first - 1;
        }
        return count - 1;
    }

    boolean inColumn(int row) {
        int end = 0;
        for (int size : columns) end += size;
        return row < end;
    }

    /**
     * The row as far down the column {@code by} to the right, round from one side to the other, or that column's last
     * if it is shorter. A row under the columns goes to the one {@code by} beside it, round likewise; without columns it
     * stays.
     */
    int across(int row, int by) {
        int first = 0;
        for (int column = 0; column < columns.length; column++) {
            if (row < first + columns[column]) {
                int target = Math.floorMod(column + by, columns.length), start = 0;
                for (int i = 0; i < target; i++) start += columns[i];
                return start + Math.min(row - first, columns[target] - 1);
            }
            first += columns[column];
        }
        return columns.length == 0 ? row : first + Math.floorMod(row - first + by, count - first);
    }
}
