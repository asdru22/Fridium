package io.github.asdru22.fridium.client;

import com.badlogic.gdx.Input.Keys;

/**
 * The keyboard and mouse as they are this frame: {@link GdxRawInput} in the game, a scripted one in tests. Keys and
 * buttons are libGDX {@code Input.Keys} and {@code Input.Buttons} codes.
 */
public interface RawInput {
    boolean keyDown(int key);

    boolean keyJustPressed(int key);

    boolean buttonDown(int button);

    boolean buttonJustPressed(int button);

    /**
     * Mouse wheel notches turned this frame, down (towards the player) positive; a trackpad gives fractions.
     */
    float scrolled();

    /**
     * Whether either Alt key is held, which changes what the wheel does.
     */
    default boolean altDown() {
        return keyDown(Keys.ALT_LEFT) || keyDown(Keys.ALT_RIGHT);
    }
}
