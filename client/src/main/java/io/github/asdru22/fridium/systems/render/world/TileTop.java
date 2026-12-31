package io.github.asdru22.fridium.systems.render.world;

import io.github.asdru22.fridium.Iso;

/**
 * The top of a tile as blocks' sprites show it, in game pixels. What lies flat on the ground and is split into a piece
 * per tile is cut along it: a piece is drawn before the block of the tile in front, so whatever of it reached over that
 * block's sprite would be hidden, leaving a gap along the seam.
 * <p>
 * It is a diamond of whole pixels: a row as wide as the tile in the middle, and {@link #ROWS} on each side of it, each
 * 4 pixels narrower than the last.
 */
final class TileTop {
    /**
     * Rows above the middle one, and below it.
     */
    static final int ROWS = 3;
    /**
     * Pixels from a tile's ground point on screen up to the middle of its top.
     */
    static final float MIDDLE = Iso.UNIT + 0.5f;
    /**
     * Tiles, along each of the view's axes, that a flat thing drawn {@link Iso#FEET} pixels up may reach nearer to the
     * camera over the tops than it does on the ground: as much lower as it is drawn than they are, and to the far
     * corner of a pixel whose middle is on a top.
     */
    static final float NEARER = (MIDDLE - Iso.FEET + 0.75f) / (2 * Iso.UNIT);

    private TileTop() {
    }

    /**
     * Pixels from the middle of the top to either end of its row {@code row}, counted from the middle one.
     */
    static float halfWidth(int row) {
        return 2 * Iso.UNIT - 2 * Math.abs(row);
    }
}
