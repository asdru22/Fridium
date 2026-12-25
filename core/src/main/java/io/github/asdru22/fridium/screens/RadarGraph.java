package io.github.asdru22.fridium.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.systems.render.PixelFont;
import io.github.asdru22.fridium.systems.render.PixelKit;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.ui.stage.UiSkin;

import java.util.Arrays;

/**
 * One hero's {@link HeroRadar} shares as a radar graph, a stat's name at the end of each axis. Drawn a font pixel at a
 * time.
 */
final class RadarGraph extends Widget {
    /**
     * Length of an axis, in font pixels.
     */
    private static final int RADIUS = 40;
    /**
     * Font pixels between an axis' end and its label.
     */
    private static final int LABEL_GAP = 4;
    private static final Color GRID = new Color(0.75f, 0.76f, 0.85f, 0.35f);

    private final PixelKit kit;
    private final HeroRadar radar;
    private final HeroClass hero;

    RadarGraph(UiSkin skin, HeroRadar radar, HeroClass hero) {
        kit = skin.kit();
        this.radar = radar;
        this.hero = hero;
    }

    /**
     * Wide enough for the label reaching farthest from the middle.
     */
    @Override
    public float getPrefWidth() {
        int reach = RADIUS;
        for (int i = 0; i < radar.axes().size(); i++) {
            int left = labelX(i);
            reach = Math.max(reach, Math.max(-left, left + labelWidth(i)));
        }
        return 2 * reach;
    }

    /**
     * With a line for the labels above and below.
     */
    @Override
    public float getPrefHeight() {
        return 2 * (RADIUS + LABEL_GAP + PixelFont.LINE);
    }

    /**
     * Draws the grid, the hero's shape, then the stat names.
     */
    @Override
    public void draw(Batch batch, float parentAlpha) {
        int x = Math.round(getX() + getWidth() / 2), y = Math.round(getY() + getHeight() / 2);
        int n = radar.axes().size();
        var full = new double[n];
        Arrays.fill(full, 1);
        var half = new double[n];
        Arrays.fill(half, 0.5);
        outline(corners(full), x, y, GRID);
        outline(corners(half), x, y, GRID);
        for (var end : corners(full)) line(0, 0, end[0], end[1], x, y, GRID);

        var shape = corners(radar.shares().get(hero));
        fill(shape, x, y);
        outline(shape, x, y, Palette.GOLD);

        for (int i = 0; i < n; i++) {
            float sin = MathUtils.sinDeg(angle(i)), up = sin * (RADIUS + LABEL_GAP);
            if (sin < -0.9f) up -= PixelFont.HEIGHT;
            else if (sin <= 0.9f) up -= PixelFont.HEIGHT / 2f;
            kit.text(label(i), x + labelX(i), y + Math.round(up), 1, Color.WHITE, parentAlpha);
        }
    }

    private String label(int i) {
        return Text.stat(radar.axes().get(i));
    }

    private int labelWidth(int i) {
        return kit.font().width(label(i));
    }

    /**
     * Font pixels from the middle to the left end of axis {@code i}'s label. It grows away from the graph: rightwards on
     * its right, leftwards on its left, centred above and below.
     */
    private int labelX(int i) {
        float cos = MathUtils.cosDeg(angle(i)), x = cos * (RADIUS + LABEL_GAP);
        if (cos < -0.1f) x -= labelWidth(i);
        else if (cos <= 0.1f) x -= labelWidth(i) / 2f;
        return Math.round(x);
    }

    /**
     * Degrees of axis {@code i}: the first points up, the rest follow clockwise.
     */
    private float angle(int i) {
        return 90 - i * 360f / radar.axes().size();
    }

    /**
     * The point {@code shares} of the way along each axis, in font pixels from the centre.
     */
    private float[][] corners(double[] shares) {
        var corners = new float[shares.length][2];
        for (int i = 0; i < shares.length; i++) {
            corners[i][0] = (float) (MathUtils.cosDeg(angle(i)) * RADIUS * shares[i]);
            corners[i][1] = (float) (MathUtils.sinDeg(angle(i)) * RADIUS * shares[i]);
        }
        return corners;
    }

    /**
     * Fills the shape a row of font pixels at a time, between each pair of edges the row crosses.
     */
    private void fill(float[][] shape, int x, int y) {
        var crossings = new float[shape.length];
        for (int row = -RADIUS; row < RADIUS; row++) {
            float at = row + 0.5f;
            int count = 0;
            for (int i = 0; i < shape.length; i++) {
                float[] a = shape[i], b = shape[(i + 1) % shape.length];
                if ((a[1] > at) != (b[1] > at)) crossings[count++] = a[0] + (at - a[1]) / (b[1] - a[1]) * (b[0] - a[0]);
            }
            Arrays.sort(crossings, 0, count);
            for (int i = 0; i + 1 < count; i += 2) {
                int from = Math.round(crossings[i]), to = Math.round(crossings[i + 1]);
                kit.rect(Palette.GOLD, 0.35f, x + from, y + row, to - from, 1);
            }
        }
    }

    private void outline(float[][] shape, int x, int y, Color color) {
        for (int i = 0; i < shape.length; i++) {
            float[] a = shape[i], b = shape[(i + 1) % shape.length];
            line(a[0], a[1], b[0], b[1], x, y, color);
        }
    }

    private void line(float x0, float y0, float x1, float y1, int x, int y, Color color) {
        int steps = Math.max(1, MathUtils.ceil(Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0))));
        for (int i = 0; i <= steps; i++) {
            float t = (float) i / steps;
            kit.rect(color, 1, x + Math.round(x0 + (x1 - x0) * t), y + Math.round(y0 + (y1 - y0) * t), 1, 1);
        }
    }
}
