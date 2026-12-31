package io.github.asdru22.fridium.systems.render.world;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.IsoView;
import io.github.asdru22.fridium.physics.Ground;

/**
 * Finds the pixels of a flat texture on the ground that lie on one tile, for what is split over tiles of different
 * heights. Only the pixels around the tile are looked at: a big ring covers hundreds of tiles, and going through its
 * whole texture for each would take longer than the rest of the frame.
 * <p>
 * Tiles are told apart by their {@link TileTop}s, by whole game pixels, and a pixel of a texture that lies between those
 * is cut where they meet.
 */
final class TilePixels {
    private final IsoView view;
    private final Vector3 corner = new Vector3();
    private final Vector2 screen = new Vector2(), world = new Vector2();

    TilePixels(IsoView view) {
        this.view = view;
    }

    /**
     * Calls {@code pixel} with each pixel, or part of one, of a texture {@code width} by {@code height}, placed at
     * (x, y), that is drawn over the top of tile ({@code tileF}, {@code tileG}) at height {@code h}.
     */
    void each(float x, float y, int width, int height, float h, int tileF, int tileG, Pixel pixel) {
        float left = Float.POSITIVE_INFINITY, right = Float.NEGATIVE_INFINITY, bottom = left, top = right;
        for (int i = 0; i < 4; i++) {
            // The tile's corners, wherever the view turned them.
            view.toScreen(corner.set(tileF + (i % 2 == 0 ? -0.5f : 0.5f), tileG + (i < 2 ? -0.5f : 0.5f), h), screen);
            left = Math.min(left, screen.x);
            right = Math.max(right, screen.x);
            bottom = Math.min(bottom, screen.y);
            top = Math.max(top, screen.y);
        }
        // From the ground point to where blocks' sprites show it, in the texture.
        float dx = Iso.SPRITE_CENTER - x, dy = TileTop.MIDDLE - y;
        int x0 = Math.max(0, (int) Math.floor(left + dx) - 1), x1 = Math.min(width - 1, (int) Math.ceil(right + dx));
        int y0 = Math.max(0, (int) Math.floor(bottom + dy) - 1), y1 = Math.min(height - 1, (int) Math.ceil(top + dy));
        for (int px = x0; px <= x1; px++) {
            for (int py = y0; py <= y1; py++) {
                cut(x + px, y + py, px, py, h, tileF, tileG, pixel);
            }
        }
    }

    /**
     * Calls {@code pixel} with what of pixel (px, py) of the texture, drawn at (left, bottom), is on the tile: all of it
     * at once when it can, else each part of it over another whole game pixel.
     */
    private void cut(float left, float bottom, int px, int py, float h, int tileF, int tileG, Pixel pixel) {
        int x = (int) Math.floor(left), y = (int) Math.floor(bottom);
        boolean a = on(x, y, h, tileF, tileG), b = on(x + 1, y, h, tileF, tileG);
        boolean c = on(x, y + 1, h, tileF, tileG), d = on(x + 1, y + 1, h, tileF, tileG);
        if (a && b && c && d) {
            pixel.at(px, py, left, bottom, left + 1, bottom + 1);
            return;
        }
        if (a) pixel.at(px, py, left, bottom, x + 1, y + 1);
        if (b && left > x) pixel.at(px, py, x + 1, bottom, left + 1, y + 1);
        if (c && bottom > y) pixel.at(px, py, left, y + 1, x + 1, bottom + 1);
        if (d && left > x && bottom > y) pixel.at(px, py, x + 1, y + 1, left + 1, bottom + 1);
    }

    /**
     * Whether the whole game pixel at (x, y) shows the top of the tile, at height {@code h}.
     */
    private boolean on(int x, int y, float h, int tileF, int tileG) {
        view.screenToWorld(x + 0.5f - Iso.SPRITE_CENTER, y + 0.5f - TileTop.MIDDLE, h, world);
        return Ground.tile(world.x) == tileF && Ground.tile(world.y) == tileG;
    }

    /**
     * Pixel (px, py) of the texture, counted from its bottom-left corner, or the part of it from (x0, y0) to (x1, y1),
     * in game pixels on screen.
     */
    interface Pixel {
        void at(int px, int py, float x0, float y0, float x1, float y1);
    }
}
