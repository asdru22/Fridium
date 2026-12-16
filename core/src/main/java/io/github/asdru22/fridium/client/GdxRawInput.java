package io.github.asdru22.fridium.client;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputProcessor;

/**
 * {@link RawInput} read from {@code Gdx.input}. The wheel cannot be polled, so {@link #scrolled} only counts for an
 * instance whose {@link #wheel} processor hears input events and whose owner calls {@link #endFrame} every frame.
 */
public final class GdxRawInput implements RawInput {
    /**
     * Notches heard since the last {@link #endFrame}.
     */
    private float notches;
    private final InputProcessor wheel = new InputAdapter() {
        @Override
        public boolean scrolled(float amountX, float amountY) {
            notches += amountY;
            return true;
        }
    };

    public InputProcessor wheel() {
        return wheel;
    }

    public void endFrame() {
        notches = 0;
    }

    @Override
    public float scrolled() {
        return notches;
    }

    @Override
    public boolean keyDown(int key) {
        return Gdx.input.isKeyPressed(key);
    }

    @Override
    public boolean keyJustPressed(int key) {
        return Gdx.input.isKeyJustPressed(key);
    }

    @Override
    public boolean buttonDown(int button) {
        return Gdx.input.isButtonPressed(button);
    }

    @Override
    public boolean buttonJustPressed(int button) {
        return Gdx.input.isButtonJustPressed(button);
    }
}
