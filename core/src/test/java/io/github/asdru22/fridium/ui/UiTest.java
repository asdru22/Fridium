package io.github.asdru22.fridium.ui;

import com.badlogic.gdx.Input.Buttons;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.math.Rectangle;
import io.github.asdru22.fridium.client.ScriptedRawInput;
import io.github.asdru22.fridium.text.Txt;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UiTest {
    private static final Rectangle BOUNDS = new Rectangle(0, 0, 10, 30);
    private static final List<String> ROWS = List.of("a", "b", "c");

    private final ScriptedRawInput input = new ScriptedRawInput();
    private float x = 100, y = 100;
    private final Ui ui = new Ui(input, new Ui.Mouse() {
        @Override
        public float x() {
            return x;
        }

        @Override
        public float y() {
            return y;
        }
    }, new Ui.Painter() {
        @Override
        public void button(Rectangle bounds, Txt label, Ui.State state) {
        }

        @Override
        public void row(Rectangle bounds, String label, Ui.State state) {
        }
    });

    private boolean button(boolean enabled) {
        ui.begin();
        boolean clicked = ui.button(BOUNDS, Txt.ROOM_START, enabled);
        ui.end();
        input.nextFrame();
        return clicked;
    }

    private Ui.Choice list(int selected) {
        ui.begin();
        var choice = ui.list(BOUNDS, ROWS, selected);
        ui.end();
        input.nextFrame();
        return choice;
    }

    private void mouse(float x, float y) {
        this.x = x;
        this.y = y;
    }

    @Test
    void clickInsideReportsOnce() {
        mouse(5, 5);
        input.pressButton(Buttons.LEFT);
        assertTrue(button(true));
        assertFalse(button(true));
    }

    @Test
    void clickOutsideOrOnDisabledReportsNothing() {
        input.pressButton(Buttons.LEFT);
        assertFalse(button(true));
        mouse(5, 5);
        input.releaseButton(Buttons.LEFT);
        input.pressButton(Buttons.LEFT);
        assertFalse(button(false));
    }

    @Test
    void hoverAndArrowsMoveOneHighlight() {
        list(0);
        // The first row is at the top: y 5 is in the third.
        mouse(5, 5);
        assertEquals(new Ui.Choice(2, false), list(0));
        input.press(Keys.UP);
        // The resting mouse does not take the highlight back.
        assertEquals(new Ui.Choice(1, false), list(2));
        input.press(Keys.ENTER);
        assertEquals(new Ui.Choice(1, true), list(1));
    }

    @Test
    void clickPicksTheRowUnderTheMouse() {
        mouse(5, 15);
        input.pressButton(Buttons.LEFT);
        assertEquals(new Ui.Choice(1, true), list(0));
    }

    private Ui.Choice twoOfFive(RowScroll scroll, int selected) {
        ui.begin();
        var choice = ui.list(BOUNDS, List.of("a", "b", "c", "d", "e"), selected, scroll);
        ui.end();
        input.nextFrame();
        return choice;
    }

    @Test
    void aLongListScrollsWithTheHighlight() {
        var scroll = new RowScroll();
        scroll.show(2);
        assertEquals(1, twoOfFive(scroll, 1).selected());
        assertEquals(0, scroll.first());
        input.press(Keys.DOWN);
        assertEquals(2, twoOfFive(scroll, 1).selected());
        assertEquals(1, scroll.first());
        input.release(Keys.DOWN);
        input.press(Keys.DOWN);
        assertEquals(0, twoOfFive(scroll, 4).selected(), "round to the top");
        assertEquals(0, scroll.first());
    }

    @Test
    void theWheelScrollsALongListAndAClickPicksWhatShows() {
        var scroll = new RowScroll();
        scroll.show(2);
        input.scroll(0.5f);
        assertEquals(0, twoOfFive(scroll, 0).selected(), "half a notch");
        input.scroll(0.5f);
        assertEquals(1, twoOfFive(scroll, 0).selected(), "the highlight stays among the rows shown");
        input.scroll(9);
        twoOfFive(scroll, 1);
        assertEquals(3, scroll.first());
        // The lower of the two rows shown.
        mouse(5, 5);
        input.pressButton(Buttons.LEFT);
        assertEquals(new Ui.Choice(4, true), twoOfFive(scroll, 3));
    }

    @Test
    void takesTheMouseOverAWidgetOrAModalWindow() {
        button(true);
        assertFalse(ui.takesMouse());
        mouse(5, 5);
        button(true);
        ui.begin();
        // Last frame's widgets still count before this frame draws them.
        assertTrue(ui.takesMouse());
        mouse(100, 100);
        ui.end();
        assertFalse(ui.takesMouse());
        ui.begin();
        ui.modal();
        ui.end();
        assertTrue(ui.takesMouse());
    }
}
