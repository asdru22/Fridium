package io.github.asdru22.fridium.client;

import com.badlogic.gdx.Input.Buttons;
import com.badlogic.gdx.Input.Keys;

/**
 * Something the player can do in a game, asked of {@link Controls} instead of a key. Menu and editor keys are not
 * actions: they stay as they are.
 */
public enum Action {
    MOVE_UP(Binding.key(Keys.W), When.ALWAYS),
    MOVE_DOWN(Binding.key(Keys.S), When.ALWAYS),
    MOVE_LEFT(Binding.key(Keys.A), When.ALWAYS),
    MOVE_RIGHT(Binding.key(Keys.D), When.ALWAYS),
    JUMP(Binding.key(Keys.SPACE), When.ALWAYS),
    /**
     * Also takes what lies under the cursor.
     */
    ATTACK(Binding.button(Buttons.LEFT), When.NO_WINDOW),
    COMBO(Binding.button(Buttons.RIGHT), When.NO_WINDOW),
    INVENTORY(Binding.key(Keys.I), When.ALWAYS),
    SKILLS(Binding.key(Keys.K), When.ALWAYS),
    NEXT_TAB(Binding.key(Keys.TAB), When.WINDOW),
    TURN_LEFT(Binding.key(Keys.Q), When.NO_WINDOW),
    TURN_RIGHT(Binding.key(Keys.E), When.NO_WINDOW),
    ARTEFACT(Binding.key(Keys.CONTROL_LEFT), When.NO_WINDOW),
    SELL_MODIFIER(Binding.key(Keys.SHIFT_LEFT), When.WINDOW),
    DETAILS_MODIFIER(Binding.key(Keys.CONTROL_LEFT), When.WINDOW),
    BACK(Binding.key(Keys.ESCAPE), When.ALWAYS);

    /**
     * While which screens an action does something.
     */
    private enum When {
        ALWAYS, WINDOW, NO_WINDOW
    }

    private final Binding defaultBinding;
    private final When when;

    Action(Binding defaultBinding, When when) {
        this.defaultBinding = defaultBinding;
        this.when = when;
    }

    public Binding defaultBinding() {
        return defaultBinding;
    }

    /**
     * Whether this and {@code other} may hold the same binding: one only acts while a window is open and the other only
     * while none is, so a press never means both.
     */
    boolean mayShareWith(Action other) {
        return when == When.WINDOW && other.when == When.NO_WINDOW
            || when == When.NO_WINDOW && other.when == When.WINDOW;
    }
}
