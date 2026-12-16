package io.github.asdru22.fridium.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.ScreenUtils;
import io.github.asdru22.fridium.client.GdxRawInput;
import io.github.asdru22.fridium.systems.render.PixelFont;
import io.github.asdru22.fridium.systems.render.PixelKit;
import io.github.asdru22.fridium.ui.PixelPainter;
import io.github.asdru22.fridium.ui.Ui;

import java.util.List;

/**
 * The look the menu screens share: a title over centred lines of text and a list of rows, all scaled to the window.
 * A frame runs from {@link #begin} to {@link #end}. Positions are screen pixels from the bottom-left corner.
 */
final class MenuPage {
    static final Color DIM = new Color(0.75f, 0.76f, 0.85f, 1f);
    static final Color ERROR = new Color(1f, 0.4f, 0.4f, 1f);
    private static final Color TITLE = new Color(1f, 0.85f, 0.4f, 1f);
    /**
     * Screen pixels per font pixel at the default 720x630 window.
     */
    private static final int MIN_SIZE = 3;

    private final PixelKit kit;
    private final Ui ui;
    private final Rectangle rows = new Rectangle();
    private int size = MIN_SIZE;
    private int width, line;

    MenuPage(PixelKit kit) {
        this.kit = kit;
        ui = new Ui(new GdxRawInput(), Ui.Mouse.window(), new PixelPainter(kit, () -> 1, () -> size));
    }

    /**
     * Clears the screen, starts drawing and writes {@code title}, {@code linesUp} lines above the middle. Returns the
     * baseline for what comes under the title.
     */
    int begin(String title, int linesUp) {
        ScreenUtils.clear(.14f, .15f, .2f, 1f);
        width = Gdx.graphics.getWidth();
        int height = Gdx.graphics.getHeight();
        size = Math.max(MIN_SIZE, Math.min(width, height) / 210);
        line = (PixelFont.HEIGHT + 4) * size;
        kit.beginScreen();
        int y = height / 2 + line * linesUp;
        kit.centered(title, TITLE, width, y, size * 2);
        return y - line * 2;
    }

    void end() {
        kit.batch().end();
        kit.batch().setColor(Color.WHITE);
    }

    void centered(String text, Color color, int y) {
        kit.centered(text, color, width, y, size);
    }

    /**
     * A centred list of {@code labels}, the first one's text baseline at {@code y}. Call between {@link Ui#begin} and
     * {@link Ui#end} of {@link #ui}.
     */
    Ui.Choice list(List<String> labels, int y, int selected) {
        int widest = labels.stream().mapToInt(row -> kit.font().width("> " + row + " <")).max().orElse(0) * size;
        rows.set((width - widest) / 2f, y - 2 * size - (labels.size() - 1) * line, widest, labels.size() * line);
        return ui.list(rows, labels, selected);
    }

    Ui ui() {
        return ui;
    }

    int width() {
        return width;
    }

    /**
     * Screen pixels per font pixel.
     */
    int size() {
        return size;
    }

    /**
     * Screen pixels from one text line to the next.
     */
    int line() {
        return line;
    }
}
