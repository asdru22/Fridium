package io.github.asdru22.fridium.screens.splash;

import com.badlogic.gdx.graphics.Color;
import io.github.asdru22.fridium.systems.render.PixelKit;

/**
 * Draws slanted lines out of font pixels, as sharp as the text next to them. Call between {@link PixelKit#beginScreen}
 * and the end of its batch.
 */
final class PixelLines {
    /**
     * Added before rounding, so a point halfway between two pixels goes to the same one from either end of the line.
     */
    private static final float TIE = 0.001f;

    private final PixelKit kit;
    private float x, y;
    private int size, dirX, dirY;

    PixelLines(PixelKit kit) {
        this.kit = kit;
    }

    /**
     * Places (0, 0) at the font pixel whose bottom-left corner is at window pixel (x, y), font pixels {@code size}
     * window pixels wide. {@code dirX} and {@code dirY}, 1 or -1, mirror what is drawn.
     */
    void place(float x, float y, int size, int dirX, int dirY) {
        this.x = x;
        this.y = y;
        this.size = size;
        this.dirX = dirX;
        this.dirY = dirY;
    }

    /**
     * Draws {@code s} one font pixel thick.
     */
    void thin(Stroke s, Color color) {
        int x1 = Math.round(s.x1()), y1 = Math.round(s.y1());
        int dx = Math.round(s.x2()) - x1, dy = Math.round(s.y2()) - y1;
        int steps = Math.max(1, Math.max(Math.abs(dx), Math.abs(dy)));
        int fromX = x1, fromY = y1, toX = x1, toY = y1;
        for (int i = 1; i <= steps; i++) {
            int px = Math.round(x1 + (float) dx * i / steps + TIE), py = Math.round(y1 + (float) dy * i / steps + TIE);
            // Pixels in one row or column are one rectangle.
            if (px != fromX && py != fromY) {
                fill(color, fromX, fromY, toX, toY);
                fromX = px;
                fromY = py;
            }
            toX = px;
            toY = py;
        }
        fill(color, fromX, fromY, toX, toY);
    }

    /**
     * Draws {@code s} {@code thickness} font pixels thick, with round ends.
     */
    void thick(Stroke s, float thickness, Color color) {
        float half = thickness / 2;
        float dx = s.x2() - s.x1(), dy = s.y2() - s.y1();
        float length2 = Math.max(dx * dx + dy * dy, TIE);
        int left = (int) Math.floor(Math.min(s.x1(), s.x2()) - half);
        int right = (int) Math.ceil(Math.max(s.x1(), s.x2()) + half);
        int bottom = (int) Math.floor(Math.min(s.y1(), s.y2()) - half);
        int top = (int) Math.ceil(Math.max(s.y1(), s.y2()) + half);
        for (int py = bottom; py <= top; py++) {
            int first = right + 1, last = left - 1;
            for (int px = left; px <= right; px++) {
                float along = Math.clamp(((px - s.x1()) * dx + (py - s.y1()) * dy) / length2, 0, 1);
                float offX = px - s.x1() - along * dx, offY = py - s.y1() - along * dy;
                if (offX * offX + offY * offY > half * half) continue;
                first = Math.min(first, px);
                last = px;
            }
            if (first <= last) fill(color, first, py, last, py);
        }
    }

    /**
     * Fills the font pixels between two opposite ones, both included.
     */
    private void fill(Color color, int x1, int y1, int x2, int y2) {
        int left = Math.min(x1 * dirX, x2 * dirX), bottom = Math.min(y1 * dirY, y2 * dirY);
        kit.rect(color, 1, x + left * size, y + bottom * size, (Math.abs(x2 - x1) + 1) * size,
            (Math.abs(y2 - y1) + 1) * size);
    }
}
