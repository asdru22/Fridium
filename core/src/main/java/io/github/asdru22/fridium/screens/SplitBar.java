package io.github.asdru22.fridium.screens;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.systems.render.PixelKit;
import io.github.asdru22.fridium.ui.stage.UiSkin;

import java.util.stream.IntStream;

/**
 * A bar split between the players by how much of a total each brought, in their colours; empty when nobody brought any.
 */
final class SplitBar extends Widget {
    /**
     * Font pixels, without the outline.
     */
    private static final int HEIGHT = 3, WIDTH = 240;

    private final PixelKit kit;
    private final int[] parts;

    /**
     * {@code parts} are the players' shares, by seat.
     */
    SplitBar(UiSkin skin, int[] parts) {
        kit = skin.kit();
        this.parts = parts;
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        float x = getX() + 1, y = getY() + 1, width = getWidth() - 2, height = getHeight() - 2;
        kit.rect(Palette.OUTLINE, parentAlpha, getX(), getY(), getWidth(), getHeight());
        kit.rect(Palette.BAR_BACK, parentAlpha, x, y, width, height);
        long sum = IntStream.of(parts).asLongStream().sum(), before = 0;
        if (sum == 0) return;
        for (int i = 0; i < parts.length; i++) {
            // Edges rounded from running totals, so the parts always fill the bar exactly.
            float from = Math.round(width * before / sum);
            before += parts[i];
            kit.rect(Palette.player(i), parentAlpha, x + from, y, Math.round(width * before / sum) - from, height);
        }
    }

    @Override
    public float getPrefWidth() {
        return WIDTH + 2;
    }

    @Override
    public float getMinWidth() {
        return 0;
    }

    @Override
    public float getPrefHeight() {
        return HEIGHT + 2;
    }
}
