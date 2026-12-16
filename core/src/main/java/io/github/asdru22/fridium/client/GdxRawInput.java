package io.github.asdru22.fridium.client;

import com.badlogic.gdx.Gdx;

/**
 * {@link RawInput} read from {@code Gdx.input}.
 */
public final class GdxRawInput implements RawInput {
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
