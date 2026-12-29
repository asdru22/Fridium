package io.github.asdru22.fridium.render;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

/**
 * Client side: a dark outlined slot holding an icon of {@link #SIZE} pixels, with a clockwise radial wipe over it: a
 * translucent white wedge, starting at twelve o'clock, that grows as the time runs out and covers the whole icon when
 * it ends.
 */
public final class RadialSlot {
    /**
     * Side of an icon, in its own pixels.
     */
    private static final int SIZE = 11;
    /**
     * Opacity of the wipe.
     */
    private static final float WIPE_ALPHA = 0.3f;
    /**
     * Per pixel of an icon, row by row from the bottom: how far round the clock it is, from 0 at twelve o'clock to 1,
     * so a pixel is wiped once the progress passes it.
     */
    private static final float[] CLOCK = new float[SIZE * SIZE];

    static {
        float mid = SIZE / 2f;
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                double angle = Math.atan2(x + 0.5f - mid, y + 0.5f - mid);
                if (angle < 0) angle += 2 * Math.PI;
                CLOCK[y * SIZE + x] = (float) (angle / (2 * Math.PI));
            }
        }
    }

    private RadialSlot() {
    }

    /**
     * Draws the slot with the icon's bottom-left corner at (x, y), each icon pixel {@code unit} wide, which is also the
     * outline's thickness, wiped up to {@code progress}, 0 to 1. Leaves the batch's colour changed.
     */
    public static void draw(PixelKit kit, TextureRegion icon, float x, float y, float unit, float progress,
                            float alpha) {
        float side = SIZE * unit;
        kit.rect(Palette.OUTLINE, alpha, x - unit, y - unit, side + 2 * unit, side + 2 * unit);
        kit.rect(Palette.BAR_BACK, alpha, x, y, side, side);
        kit.batch().setColor(1, 1, 1, alpha);
        kit.batch().draw(icon, x, y, side, side);
        if (progress > 0) wipe(kit, x, y, unit, progress, alpha);
    }

    /**
     * Draws {@code count} in the bottom right corner of the slot whose icon {@link #draw} drew at (x, y) with the same
     * {@code unit}. Leaves the batch's colour changed.
     */
    public static void count(PixelKit kit, int count, float x, float y, float unit, float alpha) {
        var text = Integer.toString(count);
        kit.text(text, x + (SIZE - kit.font().width(text)) * unit, y + unit, unit, Color.WHITE, Palette.OUTLINE, alpha);
    }

    /**
     * Covers the pixels that {@code progress} has swept past, as one rectangle per run in a row.
     */
    private static void wipe(PixelKit kit, float x, float y, float unit, float progress, float alpha) {
        for (int row = 0; row < SIZE; row++) {
            int run = -1;
            for (int col = 0; col <= SIZE; col++) {
                boolean wiped = col < SIZE && CLOCK[row * SIZE + col] < progress;
                if (wiped && run < 0) run = col;
                if (!wiped && run >= 0) {
                    kit.rect(Color.WHITE, alpha * WIPE_ALPHA, x + run * unit, y + row * unit, (col - run) * unit, unit);
                    run = -1;
                }
            }
        }
    }
}
