package io.github.asdru22.fridium.client;

import java.util.HashSet;
import java.util.Set;

/**
 * {@link RawInput} a test drives: {@link #press} and {@link #release} change what is held, {@link #nextFrame} ends the
 * frame a press counts as new in.
 */
public final class ScriptedRawInput implements RawInput {
    private final Set<Integer> keys = new HashSet<>(), newKeys = new HashSet<>();
    private final Set<Integer> buttons = new HashSet<>(), newButtons = new HashSet<>();

    public void press(int key) {
        if (keys.add(key)) newKeys.add(key);
    }

    public void release(int key) {
        keys.remove(key);
    }

    public void pressButton(int button) {
        if (buttons.add(button)) newButtons.add(button);
    }

    public void releaseButton(int button) {
        buttons.remove(button);
    }

    private float notches;

    public void scroll(float amount) {
        notches += amount;
    }

    public void nextFrame() {
        notches = 0;
        newKeys.clear();
        newButtons.clear();
    }

    @Override
    public float scrolled() {
        return notches;
    }

    @Override
    public boolean keyDown(int key) {
        return keys.contains(key);
    }

    @Override
    public boolean keyJustPressed(int key) {
        return newKeys.contains(key);
    }

    @Override
    public boolean buttonDown(int button) {
        return buttons.contains(button);
    }

    @Override
    public boolean buttonJustPressed(int button) {
        return newButtons.contains(button);
    }
}
