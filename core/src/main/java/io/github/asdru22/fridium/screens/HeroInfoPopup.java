package io.github.asdru22.fridium.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.systems.render.PixelFont;
import io.github.asdru22.fridium.systems.render.PixelKit;
import io.github.asdru22.fridium.systems.render.TextWrap;
import io.github.asdru22.fridium.text.Text;

import java.util.Arrays;

/**
 * The window over the room that tells one hero apart from the others: its name, a radar graph of its
 * {@link HeroRadar} shares and its description. Laid out and drawn in font pixels, centred in the window.
 */
final class HeroInfoPopup {
    /**
     * Length of a radar axis, in font pixels.
     */
    private static final int RADIUS = 40;
    private static final int PAD = 8;
    /**
     * Side of the square close button, and its distance from the window's corner, in font pixels.
     */
    private static final int CLOSE_SIZE = 9, CLOSE_MARGIN = 3;
    /**
     * Font pixels between an axis' end and its label.
     */
    private static final int LABEL_GAP = 4;
    private static final int LINE = PixelFont.HEIGHT + 4;
    private static final Color GRID = new Color(0.75f, 0.76f, 0.85f, 0.35f);

    private final PixelKit kit;
    private final HeroRadar radar = HeroRadar.of(Arrays.stream(HeroClass.values()).map(Heroes::of).toList());
    private final Rectangle panel = new Rectangle();
    private final Rectangle closeButton = new Rectangle();
    /**
     * The hero shown, or null while closed.
     */
    private HeroClass hero;

    HeroInfoPopup(PixelKit kit) {
        this.kit = kit;
    }

    boolean open() {
        return hero != null;
    }

    void show(HeroClass hero) {
        this.hero = hero;
    }

    void close() {
        hero = null;
    }

    /**
     * Where the window was last drawn, in window pixels.
     */
    Rectangle bounds() {
        return panel;
    }

    /**
     * Where the close button goes in the window as last drawn, in window pixels; the caller draws it.
     */
    Rectangle closeBounds() {
        return closeButton;
    }

    /**
     * Draws the open window in a {@code width} by {@code height} window, with text of {@code size} window pixels per
     * font pixel or the largest smaller one that fits. The batch must be begun in window pixels.
     */
    void draw(int width, int height, int size) {
        int labelWidth = radar.axes().stream().mapToInt(stat -> kit.font().width(Text.stat(stat))).max().orElse(0);
        int w = 2 * (PAD + labelWidth + LABEL_GAP + RADIUS);
        var lines = TextWrap.lines(kit.font(), Text.heroDescription(hero), w - 2 * PAD);
        // Title, the radar with a label line above and below, then the description.
        int radarHeight = 2 * (RADIUS + LABEL_GAP + LINE);
        int h = 2 * PAD + LINE + radarHeight + PAD + lines.size() * LINE;
        int s = size;
        while (s > 1 && (w * s > width || h * s > height)) s--;
        panel.set((width - w * s) / 2, (height - h * s) / 2, w * s, h * s);
        float side = CLOSE_SIZE * size, margin = CLOSE_MARGIN * s;
        closeButton.set(panel.x + panel.width - margin - side, panel.y + panel.height - margin - side, side, side);

        kit.rect(Color.BLACK, 0.6f, 0, 0, width, height);
        kit.rect(Palette.OUTLINE, 1, panel.x - s, panel.y - s, panel.width + 2 * s, panel.height + 2 * s);
        kit.rect(Palette.PANEL, 1, panel.x, panel.y, panel.width, panel.height);

        float middle = panel.x + panel.width / 2;
        float top = panel.y + panel.height - PAD * s;
        centered(Text.hero(hero), middle, top - PixelFont.HEIGHT * s, s, Palette.GOLD);
        float centerY = top - (LINE + radarHeight / 2f) * s;
        graph(Math.round(middle), Math.round(centerY), s);

        float y = top - (LINE + radarHeight + PAD) * s - PixelFont.HEIGHT * s;
        for (var line : lines) {
            centered(line, middle, y, s, Color.WHITE);
            y -= LINE * s;
        }
        kit.batch().setColor(Color.WHITE);
    }

    /**
     * The radar centred on window pixel (x, y): the grid, the shown hero's shape, then the stat names.
     */
    private void graph(float x, float y, int s) {
        int n = radar.axes().size();
        var full = new double[n];
        Arrays.fill(full, 1);
        var half = new double[n];
        Arrays.fill(half, 0.5);
        outline(corners(full), x, y, s, GRID);
        outline(corners(half), x, y, s, GRID);
        for (var end : corners(full)) line(0, 0, end[0], end[1], x, y, s, GRID);

        var shape = corners(radar.shares().get(hero));
        fill(shape, x, y, s);
        outline(shape, x, y, s, Palette.GOLD);

        for (int i = 0; i < n; i++) {
            float cos = MathUtils.cosDeg(angle(i)), sin = MathUtils.sinDeg(angle(i));
            var label = Text.stat(radar.axes().get(i));
            int textWidth = kit.font().width(label);
            float lx = cos * (RADIUS + LABEL_GAP), ly = sin * (RADIUS + LABEL_GAP);
            // Grows away from the graph: rightwards on its right, leftwards on its left, centred above and below.
            if (cos < -0.1f) lx -= textWidth;
            else if (cos <= 0.1f) lx -= textWidth / 2f;
            if (sin < -0.9f) ly -= PixelFont.HEIGHT;
            else if (sin <= 0.9f) ly -= PixelFont.HEIGHT / 2f;
            kit.text(label, x + Math.round(lx) * s, y + Math.round(ly) * s, s, Color.WHITE, 1);
        }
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
    private void fill(float[][] shape, float x, float y, int s) {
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
                kit.rect(Palette.GOLD, 0.35f, x + from * s, y + row * s, (to - from) * s, s);
            }
        }
    }

    private void outline(float[][] shape, float x, float y, int s, Color color) {
        for (int i = 0; i < shape.length; i++) {
            float[] a = shape[i], b = shape[(i + 1) % shape.length];
            line(a[0], a[1], b[0], b[1], x, y, s, color);
        }
    }

    private void line(float x0, float y0, float x1, float y1, float x, float y, int s, Color color) {
        int steps = Math.max(1, MathUtils.ceil(Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0))));
        for (int i = 0; i <= steps; i++) {
            float t = (float) i / steps;
            kit.rect(color, 1, x + Math.round(x0 + (x1 - x0) * t) * s, y + Math.round(y0 + (y1 - y0) * t) * s, s, s);
        }
    }

    private void centered(String text, float middle, float y, int s, Color color) {
        kit.text(text, Math.round(middle - kit.font().width(text) * s / 2f), y, s, color, 1);
    }
}
