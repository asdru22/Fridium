package io.github.asdru22.fridium.render;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Vector2;

/**
 * Client side: where the attack cooldown bar goes, one class per {@link io.github.asdru22.fridium.client.AttackBarStyle}.
 */
public interface AttackBarLook {
    /**
     * Inner size of the bar, in game pixels; the outline adds 1 on each side.
     */
    int WIDTH = 9, HEIGHT = 1;

    /**
     * Draws the bar as {@code fill} says. The caller has begun the batch in window pixels, and calls only while there is
     * something to show.
     */
    void draw(PixelKit kit, Frame frame, Fill fill);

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
     * How full the bar is, from 0 to 1, and the colours of its empty and its full part.
     */
    record Fill(float share, Color empty, Color full) {
        /**
         * An attack that is {@code readiness} ready, or a hold that far.
         */
        public static Fill attack(float readiness) {
            return new Fill(readiness, Palette.COOLDOWN_EMPTY, Color.WHITE);
        }

        /**
         * A Light Beam charged {@code fill} full, up to 1; from there to 2 the part charged beyond full lies over it.
         */
        public static Fill charge(float fill) {
            return fill <= 1 ? new Fill(fill, Palette.COOLDOWN_EMPTY, Palette.CHARGE)
                : new Fill(fill - 1, Palette.CHARGE, Palette.OVERCHARGE);
        }
    }

    /**
     * The bar with the bottom-left corner of its inside at (x, y).
     */
    static void bar(PixelKit kit, int x, int y, int size, Fill fill) {
        kit.bar(x, y, WIDTH * size, HEIGHT * size, size, size, fill.share(), 0, fill.empty(), fill.full(), 1);
    }
}
