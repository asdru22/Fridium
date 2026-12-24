package io.github.asdru22.fridium.render;

/**
 * Client side: which part of a level the minimap shows, and where. The map is seen from straight above, turned with the
 * view: its columns go right along the view's f axis and its rows up along the view's g axis. Every tile is a square of
 * {@link #cell} game pixels. A level that fits in {@link #SIDE} is shown whole, as large as whole pixels allow; of a
 * larger one, the part around whoever the camera follows, stopping at the level's edges.
 *
 * @param width    the level's tiles along f
 * @param height   the level's tiles along g
 * @param quarters quarter turns of the view, counterclockwise, 0 to 3
 */
public record MinimapLayout(int width, int height, int quarters) {
    /**
     * Longest side of the map, in game pixels.
     */
    public static final int SIDE = 64;
    /**
     * Largest side of a tile, in game pixels, so a tiny level does not look like blocks.
     */
    private static final int MAX_CELL = 3;

    /**
     * The whole map's size in tiles, as turned.
     */
    public int columns() {
        return quarters % 2 == 0 ? width : height;
    }

    public int rows() {
        return quarters % 2 == 0 ? height : width;
    }

    /**
     * The column world point (f, g) is in, counted from the left; whole for the center of a tile.
     */
    public float column(float f, float g) {
        return switch (quarters) {
            case 0 -> f;
            case 1 -> height - 1 - g;
            case 2 -> width - 1 - f;
            default -> g;
        };
    }

    /**
     * The row world point (f, g) is in, counted from the bottom; whole for the center of a tile.
     */
    public float row(float f, float g) {
        return switch (quarters) {
            case 0 -> g;
            case 1 -> f;
            case 2 -> height - 1 - g;
            default -> width - 1 - f;
        };
    }

    /**
     * Side of a tile, in game pixels.
     */
    public int cell() {
        return Math.clamp(SIDE / Math.max(width, height), 1, MAX_CELL);
    }

    /**
     * How many columns and rows are shown at once.
     */
    public int shownColumns() {
        return Math.min(columns(), SIDE / cell());
    }

    public int shownRows() {
        return Math.min(rows(), SIDE / cell());
    }

    /**
     * The leftmost column shown while the camera follows someone at (f, g).
     */
    public int firstColumn(float f, float g) {
        return first(column(f, g), shownColumns(), columns());
    }

    /**
     * The lowest row shown while the camera follows someone at (f, g).
     */
    public int firstRow(float f, float g) {
        return first(row(f, g), shownRows(), rows());
    }

    private static int first(float middle, int shown, int all) {
        return Math.clamp(Math.round(middle) - shown / 2, 0, all - shown);
    }
}
