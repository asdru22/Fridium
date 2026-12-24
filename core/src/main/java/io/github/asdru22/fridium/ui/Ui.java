package io.github.asdru22.fridium.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Buttons;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.math.Rectangle;
import io.github.asdru22.fridium.client.RawInput;
import io.github.asdru22.fridium.text.Txt;

import java.util.List;

/**
 * Client side: the widgets of one screen, immediate mode, so each is one call that draws it and reports what happened.
 * How a widget reacts to mouse and keyboard lives here; how it looks, in its {@link Painter}. Rectangles and the
 * {@link Mouse} share one unit, y up. Call every frame between {@link #begin} and {@link #end}. Also knows whether
 * the mouse belongs to the UI ({@link #takesMouse}), so a click on it never reaches the game.
 */
public final class Ui {
    /**
     * How a widget stands this frame. {@code HOVERED} is also the row the keyboard has highlighted.
     */
    public enum State {
        IDLE, HOVERED, PRESSED, DISABLED
    }

    public interface Mouse {
        float x();

        float y();

        /**
         * The mouse in window pixels, for menus.
         */
        static Mouse window() {
            return new Mouse() {
                @Override
                public float x() {
                    return Gdx.input.getX();
                }

                @Override
                public float y() {
                    return Gdx.graphics.getHeight() - Gdx.input.getY();
                }
            };
        }
    }

    /**
     * Draws widgets. Its batch is begun by whoever calls {@link Ui}.
     */
    public interface Painter {
        void button(Rectangle bounds, Txt label, State state);

        void row(Rectangle bounds, String label, State state);
    }

    /**
     * A list's highlighted row, and whether it was picked this frame.
     */
    public record Choice(int selected, boolean picked) {
    }

    private final RawInput input;
    private final Mouse mouse;
    private final Painter painter;
    private final Rectangle row = new Rectangle();
    private float lastX = Float.NaN, lastY = Float.NaN;
    /**
     * Whether the mouse moved since the last frame: only then does it move a list's highlight, so a mouse resting on a
     * row does not undo the arrow keys.
     */
    private boolean moved;
    /**
     * Whether the mouse is the UI's, by what this frame and the last one drew.
     */
    private boolean over, wasOver;

    public Ui(RawInput input, Mouse mouse, Painter painter) {
        this.input = input;
        this.mouse = mouse;
        this.painter = painter;
    }

    public void begin() {
        float x = mouse.x(), y = mouse.y();
        moved = !Float.isNaN(lastX) && (x != lastX || y != lastY);
        lastX = x;
        lastY = y;
        over = false;
    }

    public void end() {
        wasOver = over;
    }

    /**
     * Whether the mouse is over a widget or an open window. Also answers for the last frame, since input systems run
     * before the windows draw.
     */
    public boolean takesMouse() {
        return over || wasOver;
    }

    /**
     * A window over the game is open: all of the screen's mouse is the UI's.
     */
    public void modal() {
        over = true;
    }

    public boolean hovering(Rectangle bounds) {
        boolean hover = bounds.contains(mouse.x(), mouse.y());
        over |= hover;
        return hover;
    }

    /**
     * A widget the caller draws itself: whether it was clicked this frame.
     */
    public boolean area(Rectangle bounds) {
        return hovering(bounds) && clicked();
    }

    /**
     * Whether a click this frame missed {@code bounds}, such as one that closes a window.
     */
    public boolean clickedOutside(Rectangle bounds) {
        return !bounds.contains(mouse.x(), mouse.y()) && clicked();
    }

    public boolean button(Rectangle bounds, Txt label, boolean enabled) {
        boolean hover = hovering(bounds);
        painter.button(bounds, label, enabled ? state(hover) : State.DISABLED);
        return enabled && hover && clicked();
    }

    /**
     * Rows of equal height filling {@code area}, the first at the top. Moving the mouse over a row or pressing up and
     * down highlights it; a click or ENTER picks it.
     */
    public Choice list(Rectangle area, List<String> rows, int selected) {
        return list(area, rows, selected, new RowScroll());
    }

    /**
     * A {@link #list(Rectangle, List, int)} of which {@code area} holds only the rows {@code scroll} shows; the mouse
     * wheel and moving the highlight past an end bring the others in.
     */
    public Choice list(Rectangle area, List<String> rows, int selected, RowScroll scroll) {
        if (input.keyJustPressed(Keys.UP)) selected = Math.floorMod(selected - 1, rows.size());
        if (input.keyJustPressed(Keys.DOWN)) selected = Math.floorMod(selected + 1, rows.size());
        boolean picked = input.keyJustPressed(Keys.ENTER) || input.keyJustPressed(Keys.NUMPAD_ENTER);
        selected = scroll.follow(selected, rows.size(), input.scrolled());
        int first = scroll.first(), shown = scroll.shown(rows.size());
        for (int i = 0; i < shown; i++) {
            if (!hovering(place(area, i, shown))) continue;
            if (moved || clicked()) selected = first + i;
            picked |= clicked();
        }
        rows(area, rows.subList(first, first + shown), selected - first);
        return new Choice(selected, picked);
    }

    /**
     * Draws the rows of a {@link #list} without taking input, such as while it waits for a key to bind.
     */
    public void rows(Rectangle area, List<String> rows, int selected) {
        for (int i = 0; i < rows.size(); i++) {
            boolean hover = hovering(place(area, i, rows.size()));
            var state = i != selected ? State.IDLE : state(hover) == State.PRESSED ? State.PRESSED : State.HOVERED;
            painter.row(row, rows.get(i), state);
        }
    }

    private Rectangle place(Rectangle area, int index, int count) {
        float height = area.height / count;
        return row.set(area.x, area.y + area.height - (index + 1) * height, area.width, height);
    }

    private State state(boolean hover) {
        if (!hover) return State.IDLE;
        return input.buttonDown(Buttons.LEFT) ? State.PRESSED : State.HOVERED;
    }

    private boolean clicked() {
        return input.buttonJustPressed(Buttons.LEFT);
    }
}
