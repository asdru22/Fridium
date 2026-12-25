package io.github.asdru22.fridium.client;

import com.badlogic.gdx.Input.Buttons;
import com.badlogic.gdx.Input.Keys;
import io.github.asdru22.fridium.text.Txt;

import java.util.List;

/**
 * Something the player can do in a game, asked of {@link Controls} instead of a key. Menu and editor keys are not
 * actions: they stay as they are.
 */
public enum Action {
    MOVE_UP(Binding.key(Keys.W), When.ALWAYS, Txt.OPTIONS_MOVE_UP),
    MOVE_DOWN(Binding.key(Keys.S), When.ALWAYS, Txt.OPTIONS_MOVE_DOWN),
    MOVE_LEFT(Binding.key(Keys.A), When.ALWAYS, Txt.OPTIONS_MOVE_LEFT),
    MOVE_RIGHT(Binding.key(Keys.D), When.ALWAYS, Txt.OPTIONS_MOVE_RIGHT),
    JUMP(Binding.key(Keys.SPACE), When.ALWAYS, Txt.OPTIONS_JUMP),
    /**
     * Also takes what lies under the cursor.
     */
    ATTACK(Binding.button(Buttons.LEFT), When.NO_WINDOW, Txt.OPTIONS_ATTACK),
    COMBO(Binding.button(Buttons.RIGHT), When.NO_WINDOW, Txt.OPTIONS_COMBO),
    INVENTORY(Binding.key(Keys.I), When.ALWAYS, Txt.OPTIONS_INVENTORY),
    SKILLS(Binding.key(Keys.K), When.ALWAYS, Txt.OPTIONS_SKILLS),
    NEXT_TAB(Binding.key(Keys.TAB), When.WINDOW, Txt.OPTIONS_NEXT_TAB),
    TURN_LEFT(Binding.key(Keys.Q), When.NO_WINDOW, Txt.OPTIONS_TURN_LEFT),
    TURN_RIGHT(Binding.key(Keys.E), When.NO_WINDOW, Txt.OPTIONS_TURN_RIGHT),
    ARTEFACT_1(Binding.key(Keys.CONTROL_LEFT), When.NO_WINDOW, Txt.OPTIONS_ARTEFACT_1),
    ARTEFACT_2(Binding.key(Keys.SHIFT_LEFT), When.NO_WINDOW, Txt.OPTIONS_ARTEFACT_2),
    SELL_MODIFIER(Binding.key(Keys.SHIFT_LEFT), When.WINDOW, Txt.OPTIONS_SELL_MODIFIER),
    DETAILS_MODIFIER(Binding.key(Keys.CONTROL_LEFT), When.WINDOW, Txt.OPTIONS_DETAILS_MODIFIER),
    DROP_ITEM(Binding.key(Keys.Q), When.WINDOW, Txt.OPTIONS_DROP_ITEM),
    /**
     * Shows or hides the minimap.
     */
    MINIMAP(Binding.key(Keys.M), When.NO_WINDOW, Txt.OPTIONS_MINIMAP),
    CONSOLE(Binding.key(Keys.T), When.NO_WINDOW, Txt.OPTIONS_CONSOLE),
    BACK(Binding.key(Keys.ESCAPE), When.ALWAYS, Txt.OPTIONS_BACK_KEY);

    /**
     * The keys of the artefact slots, in the order of {@code items/EquipSlot.ARTEFACTS}.
     */
    public static final List<Action> ARTEFACTS = List.of(ARTEFACT_1, ARTEFACT_2);

    /**
     * While which screens an action does something.
     */
    private enum When {
        ALWAYS, WINDOW, NO_WINDOW
    }

    private final Binding defaultBinding;
    private final When when;

    private final Txt title;

    Action(Binding defaultBinding, When when, Txt title) {
        this.title = title;
        this.defaultBinding = defaultBinding;
        this.when = when;
    }

    /**
     * Its name on the options screen.
     */
    public Txt title() {
        return title;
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
