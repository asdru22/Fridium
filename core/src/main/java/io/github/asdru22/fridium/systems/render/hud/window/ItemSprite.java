package io.github.asdru22.fridium.systems.render.hud.window;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import io.github.asdru22.fridium.looks.InventorySprites;
import io.github.asdru22.fridium.ui.GamePixels;

/**
 * Client side: how an {@link InventorySprites} sprite is drawn in a cell, or as if it were in one.
 */
final class ItemSprite {
    private ItemSprite() {
    }

    /**
     * Draws {@code region} centred on {@code centerX}, {@code centerY}, each of its pixels a whole number of screen
     * pixels, as many as fill a cell {@code cell} game pixels wide short of a one pixel margin.
     */
    static void draw(GamePixels canvas, TextureRegion region, int cell, float centerX, float centerY) {
        int scale = canvas.scale();
        int pixel = Math.max(1, Math.round((cell - 2) * scale / (float) InventorySprites.SIZE));
        int side = InventorySprites.SIZE * pixel;
        canvas.draw(region, Math.round(centerX * scale - side / 2f) / (float) scale,
            Math.round(centerY * scale - side / 2f) / (float) scale, side / (float) scale, side / (float) scale);
    }
}
