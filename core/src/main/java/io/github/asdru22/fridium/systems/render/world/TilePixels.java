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
 */
final class TilePixels {
    private final IsoView view;
    private final Vector3 corner = new Vector3();
    private final Vector2 screen = new Vector2(), world = new Vector2();

    TilePixels(IsoView view) {
        this.view = view;
    }

    /**
     * Calls {@code pixel} with each pixel of a texture {@code width} by {@code height}, placed at (x, y), whose ground
     * point at height {@code h} is on tile ({@code tileF}, {@code tileG}). {@code lift} and {@code shift} are the y and
     * x offsets the texture was placed with from the sprite anchor.
     */
    void each(float x, float y, int width, int height, float lift, float shift, float h, int tileF, int tileG,
              Pixel pixel) {
        float left = Float.POSITIVE_INFINITY, right = Float.NEGATIVE_INFINITY, bottom = left, top = right;
        for (int i = 0; i < 4; i++) {
            // The tile's corners, wherever the view turned them.
            view.toScreen(corner.set(tileF + (i % 2 == 0 ? -0.5f : 0.5f), tileG + (i < 2 ? -0.5f : 0.5f), h), screen);
            left = Math.min(left, screen.x);
            right = Math.max(right, screen.x);
            bottom = Math.min(bottom, screen.y);
            top = Math.max(top, screen.y);
        }
        // From the ground point back to the texture: past the sprite anchor and the lift.
        float dx = Iso.SPRITE_CENTER + shift - x, dy = lift - y;
        int x0 = Math.max(0, (int) Math.floor(left + dx) - 1), x1 = Math.min(width - 1, (int) Math.ceil(right + dx));
        int y0 = Math.max(0, (int) Math.floor(bottom + dy) - 1), y1 = Math.min(height - 1, (int) Math.ceil(top + dy));
        for (int px = x0; px <= x1; px++) {
            for (int py = y0; py <= y1; py++) {
                view.screenToWorld(px + 0.5f - dx, py + 0.5f - dy, h, world);
                if (Ground.tile(world.x) == tileF && Ground.tile(world.y) == tileG) pixel.at(px, py);
            }
        }
    }

    /**
     * One pixel of the texture, counted from its bottom-left corner.
     */
    interface Pixel {
        void at(int px, int py);
    }
}
