package io.github.asdru22.fridium.client;

import com.badlogic.gdx.Input.Buttons;
import com.badlogic.gdx.Input.Keys;

import io.github.asdru22.fridium.strings.Txt;
import io.github.asdru22.fridium.text.Text;

import java.util.Map;
import java.util.Optional;
import java.util.function.IntFunction;

/**
 * The key or mouse button an {@link Action} is bound to, if any. {@link #save} and {@link #parse} are its stored form.
 */
public sealed interface Binding {
    static Binding key(int code) {
        return new Key(code);
    }

    static Binding button(int code) {
        return new Button(code);
    }

    /**
     * No key and no button, for an action that waits for the player to give it one.
     */
    static Binding none() {
        return new None();
    }

    /**
     * The binding {@link #save} wrote as {@code text}, empty if it is none.
     */
    static Optional<Binding> parse(String text) {
        Map<String, IntFunction<Binding>> kinds = Map.of(Key.PREFIX, Binding::key, Button.PREFIX, Binding::button,
            None.PREFIX, code -> none());
        int colon = text.indexOf(':');
        var kind = kinds.get(text.substring(0, colon + 1));
        if (kind == null) return Optional.empty();
        try {
            return Optional.of(kind.apply(Integer.parseInt(text.substring(colon + 1))));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    boolean down(RawInput input);

    boolean justPressed(RawInput input);

    String label();

    String save();

    /**
     * A keyboard key. Shift, Ctrl and Alt stand for the pair of them: either side of the keyboard works, and both are
     * the same binding.
     */
    record Key(int code) implements Binding {
        private static final String PREFIX = "key:";

        /**
         * A modifier: the two keys that are it, and its name.
         */
        private record Pair(int left, int right, String label) {
        }

        private static final Pair[] PAIRS = {
            new Pair(Keys.SHIFT_LEFT, Keys.SHIFT_RIGHT, "Shift"),
            new Pair(Keys.CONTROL_LEFT, Keys.CONTROL_RIGHT, "Ctrl"),
            new Pair(Keys.ALT_LEFT, Keys.ALT_RIGHT, "Alt"),
        };

        public Key {
            for (var pair : PAIRS) if (code == pair.right) code = pair.left;
        }

        private Optional<Pair> pair() {
            for (var pair : PAIRS) if (code == pair.left) return Optional.of(pair);
            return Optional.empty();
        }

        @Override
        public boolean down(RawInput input) {
            return input.keyDown(code) || pair().map(p -> input.keyDown(p.right)).orElse(false);
        }

        @Override
        public boolean justPressed(RawInput input) {
            return input.keyJustPressed(code) || pair().map(p -> input.keyJustPressed(p.right)).orElse(false);
        }

        @Override
        public String label() {
            return pair().map(Pair::label).orElseGet(this::name);
        }

        /**
         * Its name in libGDX, which has none for some keys, such as the one beside the left Shift of a European keyboard,
         * and refuses codes that are no key, as a settings file changed by hand may hold.
         */
        private String name() {
            var name = code >= 0 && code <= Keys.MAX_KEYCODE ? Keys.toString(code) : null;
            return name != null ? name : Text.get(Txt.BINDING_KEY, code);
        }

        @Override
        public String save() {
            return PREFIX + code;
        }
    }

    /**
     * Nothing: never pressed.
     */
    record None() implements Binding {
        private static final String PREFIX = "none:";

        @Override
        public boolean down(RawInput input) {
            return false;
        }

        @Override
        public boolean justPressed(RawInput input) {
            return false;
        }

        @Override
        public String label() {
            return "-";
        }

        @Override
        public String save() {
            return PREFIX + 0;
        }
    }

    /**
     * A mouse button.
     */
    record Button(int code) implements Binding {
        private static final String PREFIX = "button:";
        private static final Map<Integer, String> LABELS = Map.of(
            Buttons.LEFT, "Left click", Buttons.RIGHT, "Right click", Buttons.MIDDLE, "Middle click");

        @Override
        public boolean down(RawInput input) {
            return input.buttonDown(code);
        }

        @Override
        public boolean justPressed(RawInput input) {
            return input.buttonJustPressed(code);
        }

        @Override
        public String label() {
            return LABELS.getOrDefault(code, "Mouse " + (code + 1));
        }

        @Override
        public String save() {
            return PREFIX + code;
        }
    }
}
