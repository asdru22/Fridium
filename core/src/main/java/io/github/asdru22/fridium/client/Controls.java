package io.github.asdru22.fridium.client;

import com.badlogic.gdx.Input.Buttons;
import com.badlogic.gdx.Input.Keys;

import java.util.Optional;

/**
 * The one place a game reads input for {@link Action}s: callers ask about an action, never a key. Which key or button
 * that is comes from the {@link Settings}, which rebinding changes; saving them is the caller's job.
 */
public final class Controls {
    private final Settings settings;
    private final RawInput input;

    public Controls(Settings settings, RawInput input) {
        this.settings = settings;
        this.input = input;
    }

    /**
     * Whether {@code action} is held.
     */
    public boolean down(Action action) {
        return settings.binding(action).down(input);
    }

    /**
     * Whether {@code action} was pressed this frame.
     */
    public boolean justPressed(Action action) {
        return settings.binding(action).justPressed(input);
    }

    /**
     * The name of the key or button {@code action} is on.
     */
    public String label(Action action) {
        return settings.binding(action).label();
    }

    /**
     * The key or mouse button pressed this frame, whatever it does now, for the options screen to bind.
     */
    public Optional<Binding> pressed() {
        for (int key = 1; key <= Keys.MAX_KEYCODE; key++)
            if (input.keyJustPressed(key)) return Optional.of(Binding.key(key));
        for (int button = Buttons.LEFT; button <= Buttons.FORWARD; button++)
            if (input.buttonJustPressed(button)) return Optional.of(Binding.button(button));
        return Optional.empty();
    }

    /**
     * Binds {@code action} to {@code binding}, unless another action it may not share with holds it: that action is then
     * returned and nothing changes.
     */
    public Optional<Action> rebind(Action action, Binding binding) {
        for (var other : Action.values()) {
            if (other != action && !action.mayShareWith(other) && settings.binding(other).equals(binding))
                return Optional.of(other);
        }
        settings.bind(action, binding);
        return Optional.empty();
    }

    /**
     * Every action back to its default binding.
     */
    public void reset() {
        for (var action : Action.values()) settings.bind(action, action.defaultBinding());
    }
}
