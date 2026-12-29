package io.github.asdru22.fridium.launch;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import io.github.asdru22.fridium.client.GameEnd;

import java.util.function.Consumer;

/**
 * The end of a game played from creative mode: P, which started it, also goes back to the editor, as leaving from the options does.
 *
 * @param back goes back to the editor, saying why if the message is not null
 */
public record BackToEditor(Consumer<String> back) implements GameEnd {
    @Override
    public void leave(String message) {
        back.accept(message);
    }

    @Override
    public boolean asked() {
        return Gdx.input.isKeyJustPressed(Keys.P);
    }
}
