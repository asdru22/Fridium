package io.github.asdru22.fridium.render;

import io.github.asdru22.fridium.systems.render.PixelFont;

/**
 * Client side: where each part of the bottom HUD goes, worked out in one place so the systems drawing them never
 * disagree. All in whole game pixels, origin at the window's bottom-left corner; every rectangle includes its one pixel
 * outline. Health and mana stand side by side at the bottom centre, the XP bar spans both above them with the level
 * over it, the artefact slots stand right of the bars and the own hero's effects left of them.
 *
 * @param width the window's width in game pixels
 */
public record HudLayout(int width) {
    /**
     * Game pixels from the window's bottom edge to the bars.
     */
    private static final int MARGIN = 4;
    /**
     * Game pixels between the health and mana bars, and between the bars and what stands beside them.
     */
    private static final int BAR_GAP = 4, SIDE_GAP = 3;
    /**
     * Widest a bar's inside gets; a narrow window shrinks it so the effects still fit.
     */
    private static final int BAR_WIDTH = 58;
    /**
     * Heights with the outline; the text in a health or mana bar keeps a pixel free above and below.
     */
    private static final int BAR_HEIGHT = PixelFont.HEIGHT + 4, XP_HEIGHT = 3;
    /**
     * Side of an effect or artefact slot: an 11 pixel icon and its outline.
     */
    public static final int SLOT = 13;
    /**
     * Game pixels between two artefact slots.
     */
    public static final int ARTEFACT_GAP = 3;
    /**
     * Effects in one row of the grid before a new row starts above.
     */
    public static final int ROW = 4;
    /**
     * Game pixels between the level number and the combo text above.
     */
    private static final int TEXT_GAP = 3;

    public record Rect(int x, int y, int w, int h) {
    }

    private int barWidth() {
        int side = ROW * SLOT + SIDE_GAP + 1;
        // Besides the two insides: the gap and 2 pixels of outline each.
        return Math.clamp((width - 2 * side - BAR_GAP - 4) / 2, 1, BAR_WIDTH);
    }

    private int left() {
        return (width - (2 * (barWidth() + 2) + BAR_GAP)) / 2;
    }

    private int right() {
        return left() + 2 * (barWidth() + 2) + BAR_GAP;
    }

    public Rect health() {
        return new Rect(left(), MARGIN, barWidth() + 2, BAR_HEIGHT);
    }

    public Rect mana() {
        return new Rect(right() - barWidth() - 2, MARGIN, barWidth() + 2, BAR_HEIGHT);
    }

    public Rect xp() {
        return new Rect(left(), MARGIN + BAR_HEIGHT + 1, right() - left(), XP_HEIGHT);
    }

    /**
     * Baseline of the level number, centred on the window.
     */
    public int levelBaseline() {
        var xp = xp();
        return xp.y() + xp.h() + 1;
    }

    /**
     * Baseline of the combo text, above the level number.
     */
    public int comboBaseline() {
        return levelBaseline() + PixelFont.HEIGHT + TEXT_GAP;
    }

    /**
     * Slot of artefact slot {@code i}, from 0: they stand in a row right of the bars.
     */
    public Rect artefact(int i) {
        return new Rect(right() + SIDE_GAP + i * (SLOT + ARTEFACT_GAP), MARGIN, SLOT, SLOT);
    }

    /**
     * Slot of the {@code i}th effect: the grid fills from the bars outward, a new row above every {@link #ROW}.
     */
    public Rect effect(int i) {
        return new Rect(left() - SIDE_GAP - (i % ROW + 1) * SLOT, MARGIN + i / ROW * SLOT, SLOT, SLOT);
    }
}
