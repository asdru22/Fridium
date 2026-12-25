package io.github.asdru22.fridium.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.ScreenUtils;
import io.github.asdru22.fridium.client.GdxRawInput;
import io.github.asdru22.fridium.systems.render.PixelFont;
import io.github.asdru22.fridium.systems.render.PixelKit;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.text.Txt;
import io.github.asdru22.fridium.ui.PixelPainter;
import io.github.asdru22.fridium.ui.RowScroll;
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
    /**
     * Font pixels {@link #wrapped} text keeps free on either side.
     */
    private static final int MARGIN = 6;

    private final PixelKit kit;
    private final Ui ui;
    private final Rectangle rows = new Rectangle();
    private final GdxRawInput input = new GdxRawInput();
    private final RowScroll scroll = new RowScroll();
    private int size = MIN_SIZE;
    private int width, line;

    MenuPage(PixelKit kit) {
        this.kit = kit;
        ui = new Ui(input, Ui.Mouse.window(), new PixelPainter(kit, () -> 1, () -> size));
    }

    /**
     * Listens to the mouse wheel, which scrolls a long {@link #list(List, int, int, int)}. Call as the screen shows,
     * and {@link #hide} as it goes.
     */
    void show() {
        Gdx.input.setInputProcessor(input.wheel());
    }

    void hide() {
        if (Gdx.input.getInputProcessor() == input.wheel()) Gdx.input.setInputProcessor(null);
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
        input.endFrame();
    }

    void centered(String text, Color color, int y) {
        kit.centered(text, color, width, y, size);
    }

    /**
     * {@link #centered}, going on in lines under it when it is too wide for the window. Returns the baseline for what
     * comes under it.
     */
    int wrapped(String text, Color color, int y) {
        for (var row : kit.font().wrap(text, (float) width / size - 2 * MARGIN)) {
            centered(row, color, y);
            y -= line;
        }
        return y;
    }

    /**
     * Screen pixels a button needs for the widest of {@code labels}.
     */
    int buttonWidth(Txt... labels) {
        int widest = 0;
        for (var label : labels) widest = Math.max(widest, kit.font().width(Text.get(label)));
        return (widest + 8) * size;
    }

    /**
     * A centred list of {@code labels}, the first one's text baseline at {@code y}. Call between {@link Ui#begin} and
     * {@link Ui#end} of {@link #ui}.
     */
    Ui.Choice list(List<String> labels, int y, int selected) {
        return list(labels, y, selected, 0);
    }

    /**
     * A {@link #list(List, int, int)} that scrolls when its rows and {@code below} lines of text under them do not fit
     * the window; dots above and below it tell there are more rows. {@link #listed} says how many it shows.
     */
    Ui.Choice list(List<String> labels, int y, int selected, int below) {
        scroll.show(y / line - below);
        int shown = scroll.shown(labels.size());
        int widest = labels.stream().mapToInt(row -> kit.font().width("> " + row + " <")).max().orElse(0) * size;
        rows.set((width - widest) / 2f, y - 2 * size - (shown - 1) * line, widest, shown * line);
        var choice = ui.list(rows, labels, selected, scroll);
        if (scroll.first() > 0) centered("...", DIM, y + line);
        if (scroll.first() + shown < labels.size()) centered("...", DIM, y - shown * line);
        return choice;
    }

    /**
     * How many of {@code count} rows the last list showed.
     */
    int listed(int count) {
        return scroll.shown(count);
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
