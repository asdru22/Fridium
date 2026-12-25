package io.github.asdru22.fridium.client;

import com.badlogic.gdx.Input.Buttons;
import com.badlogic.gdx.Input.Keys;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RebindTest {
    private final ScriptedRawInput input = new ScriptedRawInput();
    private final Settings settings = new Settings();
    private int saved;
    private final Rebind rebind = new Rebind(new Controls(settings, input), () -> saved++);

    /**
     * What a frame does: it looks for a press, and a row picked in it acts once it is drawn.
     */
    private void frame(Runnable after) {
        rebind.update();
        after.run();
        input.nextFrame();
    }

    private void frame() {
        frame(() -> {
        });
    }

    @Test
    void enterThatStartsItIsNotBound() {
        input.press(Keys.ENTER);
        frame(() -> rebind.start(Action.JUMP));
        // Still held.
        frame();
        assertTrue(rebind.waitsFor(Action.JUMP));
        assertEquals(Action.JUMP.defaultBinding(), settings.binding(Action.JUMP));

        input.press(Keys.J);
        frame();
        assertFalse(rebind.waiting());
        assertEquals(Binding.key(Keys.J), settings.binding(Action.JUMP));
        assertEquals(1, saved);
    }

    @Test
    void escapeCancels() {
        frame(() -> rebind.start(Action.JUMP));
        input.press(Keys.ESCAPE);
        frame();
        assertFalse(rebind.waiting());
        assertEquals(Action.JUMP.defaultBinding(), settings.binding(Action.JUMP));
        assertEquals(Optional.empty(), rebind.clash());
        assertEquals(0, saved);
    }

    @Test
    void escapeIsAKeyForGoingBack() {
        settings.bind(Action.BACK, Binding.key(Keys.J));
        frame(() -> rebind.start(Action.BACK));
        input.press(Keys.ESCAPE);
        frame();
        assertEquals(Binding.key(Keys.ESCAPE), settings.binding(Action.BACK));
    }

    @Test
    void clashIsToldUntilTheNextOneStarts() {
        frame(() -> rebind.start(Action.JUMP));
        input.press(Keys.W);
        frame();
        assertFalse(rebind.waiting());
        assertEquals(Optional.of(new Rebind.Clash(Binding.key(Keys.W), Action.MOVE_UP)), rebind.clash());
        assertEquals(0, saved);

        frame(() -> rebind.start(Action.JUMP));
        assertEquals(Optional.empty(), rebind.clash());
        input.pressButton(Buttons.MIDDLE);
        frame();
        assertEquals(Binding.button(Buttons.MIDDLE), settings.binding(Action.JUMP));
    }
}
