package io.github.asdru22.fridium.render;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.systems.render.PixelKit;

/**
 * Client side: where the attack cooldown bar goes, one class per {@link io.github.asdru22.fridium.client.AttackBarStyle}.
 */
public interface AttackBarLook {
    /**
     * Inner size of the bar, in game pixels; the outline adds 1 on each side.
     */
    int WIDTH = 9, HEIGHT = 1;

    /**
     * Draws the bar {@code readiness} full. The caller has begun the batch in window pixels, and calls only while the
     * attack cools down.
     */
    void draw(PixelKit kit, Frame frame, float readiness);

    /**
     * What a look may hang the bar on, in window pixels from the bottom-left corner.
     *
     * @param size     screen pixels per game pixel
     * @param cursorX  left edge of a bar centred under the cursor
     * @param cursorY  its bottom edge
     * @param grabbing whether the grab cursor shows instead of the hero's
     * @param heroFeet the middle of the own hero's feet, or null while there is none
     */
    record Frame(int size, int cursorX, int cursorY, boolean grabbing, Vector2 heroFeet) {
    }

    /**
     * The bar with the bottom-left corner of its inside at (x, y).
     */
    static void bar(PixelKit kit, int x, int y, int size, float readiness) {
        kit.bar(x, y, WIDTH * size, HEIGHT * size, size, size, readiness, 0, Palette.COOLDOWN_EMPTY, Color.WHITE, 1);
    }
}
