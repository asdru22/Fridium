package io.github.asdru22.fridium.systems.render.hud.window;

import com.badlogic.gdx.graphics.Color;
import io.github.asdru22.fridium.ui.GamePixels;

/**
 * Client side: the straight runs the lines of a skill tree are made of.
 */
final class TreeLines {
    /**
     * Game pixels of each dash, and of each gap, in a dashed line.
     */
    private static final int DASH = 2;

    private TreeLines() {
    }

    /**
     * A one pixel wide line, {@code w} by {@code h} game pixels; dashed in runs of {@link #DASH} pixels on and off.
     */
    static void segment(GamePixels canvas, Color color, int x, int y, int w, int h, boolean dashed) {
        if (!dashed) {
            canvas.fill(color, x, y, w, h);
            return;
        }
        boolean across = w >= h;
        int length = across ? w : h;
        for (int at = 0; at < length; at += 2 * DASH) {
            int run = Math.min(DASH, length - at);
            if (across) canvas.fill(color, x + at, y, run, h);
            else canvas.fill(color, x, y + at, w, run);
        }
    }
}
