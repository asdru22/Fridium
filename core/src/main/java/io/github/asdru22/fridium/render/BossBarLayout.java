package io.github.asdru22.fridium.render;

import io.github.asdru22.fridium.systems.render.PixelFont;

/**
 * Client side: where the health of bosses goes at the top centre of the window, one under the other: a name, the bar
 * under it and the boss's effects under that. All in whole game pixels, origin at the window's bottom-left corner. It
 * leaves the corners free, one of which holds the minimap.
 *
 * @param width  the window's width in game pixels
 * @param height the window's height in game pixels
 */
public record BossBarLayout(int width, int height) {
    /**
     * Game pixels from the window's top edge to the first name, and between a bar, its name and its effects.
     */
    private static final int MARGIN = 4, GAP = 2;
    /**
     * Game pixels kept free on each side of a bar, and the widest and narrowest a bar gets, outline included.
     */
    private static final int SIDE = 70, WIDEST = 160, NARROWEST = 40;
    private static final int BAR_HEIGHT = 7;
    /**
     * Game pixels one boss takes from the next.
     */
    private static final int ROW = PixelFont.HEIGHT + BAR_HEIGHT + HudLayout.SLOT + 3 * GAP;

    /**
     * Baseline of the name of boss {@code i}, from 0.
     */
    public int name(int i) {
        return height - MARGIN - PixelFont.HEIGHT - i * ROW;
    }

    /**
     * The bar of boss {@code i}, its outline included.
     */
    public HudLayout.Rect bar(int i) {
        int w = Math.clamp(width - 2 * SIDE, NARROWEST, WIDEST);
        return new HudLayout.Rect((width - w) / 2, name(i) - GAP - BAR_HEIGHT, w, BAR_HEIGHT);
    }

    /**
     * Slot of effect {@code e} of {@code effects} in all of boss {@code i}, in a row under the bar's middle.
     */
    public HudLayout.Rect effect(int i, int e, int effects) {
        return new HudLayout.Rect((width - effects * HudLayout.SLOT) / 2 + e * HudLayout.SLOT,
            bar(i).y() - GAP - HudLayout.SLOT, HudLayout.SLOT, HudLayout.SLOT);
    }
}
