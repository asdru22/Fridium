package io.github.asdru22.fridium.entities;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion;
import com.badlogic.gdx.utils.Disposable;

/**
 * The game's own sprite sheet, {@code sprites.png}: a grid of 16x17-pixel cells, so new sprites are added by drawing
 * into the next free cell or row with any image editor. Row 0 holds the level's blocks; each row after it one
 * character (see {@link CharacterSprites}), drawn without its outline, which the renderer's shader adds. Sheet may
 * grow in width and height by whole cells.
 */
public final class SpriteSheet implements Disposable {
    /**
     * Size of one cell in pixels, the frame size of the isometric-trpg asset pack the sprites come from.
     */
    public static final int CELL_W = 16, CELL_H = 17;

    private static final String FILE = "sprites.png";

    private final Texture texture = new Texture(FILE);

    /**
     * The cell at {@code column}, {@code row}, counted from the top left from 0.
     *
     * @throws IllegalArgumentException if the cell lies outside the sheet
     */
    public AtlasRegion cell(int column, int row) {
        int x = column * CELL_W, y = row * CELL_H;
        if (column < 0 || row < 0 || x + CELL_W > texture.getWidth() || y + CELL_H > texture.getHeight())
            throw new IllegalArgumentException("No cell " + column + "," + row + " in " + FILE);
        return new AtlasRegion(texture, x, y, CELL_W, CELL_H);
    }

    @Override
    public void dispose() {
        texture.dispose();
    }
}
