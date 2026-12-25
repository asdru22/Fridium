package io.github.asdru22.fridium.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import io.github.asdru22.fridium.content.heroes.HeroDef;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.stats.StatGroup;
import io.github.asdru22.fridium.systems.render.PixelFont;
import io.github.asdru22.fridium.systems.render.PixelKit;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.ui.stage.UiSkin;
import io.github.asdru22.fridium.ui.stage.UiStage;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * A hero's base stats, a line each: those not 0, but for the {@link StatGroup#OTHER} ones, which do not tell heroes
 * apart. They are too long for a card in the size of the other texts, so they take the largest smaller one that fits, in
 * whole window pixels per font pixel.
 */
final class StatLines extends Widget {
    private record Line(String label, String value) {
    }

    private final PixelKit kit;
    private final List<Line> lines = new ArrayList<>();
    /**
     * Font pixels of the widest line, a space between its label and its value.
     */
    private int widest;
    /**
     * What {@link #getPrefHeight} said for the width last laid out.
     */
    private float lastHeight;

    StatLines(UiSkin skin, HeroDef hero) {
        kit = skin.kit();
        for (var stat : Stat.values()) {
            var value = hero.stats().get(stat);
            if (value == null || value == 0 || stat.group() == StatGroup.OTHER) continue;
            var line = new Line(Text.stat(stat), number(value));
            lines.add(line);
            widest = Math.max(widest, kit.font().width(line.label + " " + line.value));
        }
    }

    /**
     * Window pixels per unit of the stage.
     */
    private int pixels() {
        return getStage() instanceof UiStage stage ? stage.pixels() : 1;
    }

    /**
     * The size, in window pixels per font pixel, at which the lines fit {@code width} by {@code height}, at least 1.
     */
    private int size(float width, float height) {
        int size = Math.max(1, pixels() - 1);
        while (size > 1 && (widest * size > width * pixels() || height(size) > height)) size--;
        return size;
    }

    private float height(int size) {
        return (float) lines.size() * PixelFont.LINE * size / pixels();
    }

    @Override
    public void layout() {
        // The width decides the size, and so the height, as for a text that wraps.
        if (lastHeight == getPrefHeight()) return;
        lastHeight = getPrefHeight();
        invalidateHierarchy();
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        validate();
        float size = (float) size(getWidth(), getHeight()) / pixels(), y = getTop() - PixelFont.HEIGHT * size;
        for (var line : lines) {
            kit.text(line.label, getX(), y, size, Palette.DIM, parentAlpha);
            kit.text(line.value, getRight() - kit.font().width(line.value) * size, y, size, Color.WHITE, parentAlpha);
            y -= PixelFont.LINE * size;
        }
    }

    @Override
    public float getPrefWidth() {
        return (float) widest * size(Float.MAX_VALUE, Float.MAX_VALUE) / pixels();
    }

    @Override
    public float getMinWidth() {
        return (float) widest / pixels();
    }

    @Override
    public float getPrefHeight() {
        return height(size(getWidth(), Float.MAX_VALUE));
    }

    @Override
    public float getMinHeight() {
        return height(1);
    }

    /**
     * A whole number without decimals, any other with at most two.
     */
    private static String number(double value) {
        if (value == Math.rint(value)) return String.valueOf((long) value);
        var text = String.format(Locale.ROOT, "%.2f", value);
        return text.replaceAll("0+$", "");
    }
}
