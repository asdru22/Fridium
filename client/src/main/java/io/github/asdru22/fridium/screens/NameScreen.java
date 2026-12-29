package io.github.asdru22.fridium.screens;

import com.badlogic.gdx.Input.Keys;
import io.github.asdru22.fridium.net.PlayerNames;
import io.github.asdru22.fridium.strings.Txt;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.ui.stage.CleanField;
import io.github.asdru22.fridium.ui.stage.MenuStage;
import io.github.asdru22.fridium.ui.stage.UiSkin;

import java.util.function.Consumer;

/**
 * The player types the name others see it by, kept for every later game: asked once before the first menu, and again
 * only from the options of the menu, never during a game. ENTER keeps it, then goes on to {@code done}; Escape goes
 * there unchanged, unless there is no name yet.
 */
public final class NameScreen extends MenuStage {
    /**
     * Why ENTER did nothing, until something is typed, or null.
     */
    private String refusal;

    /**
     * Starts from {@code name}, empty for none yet, and gives the one typed to {@code keep}.
     */
    public NameScreen(UiSkin skin, String name, Consumer<String> keep, Runnable done) {
        super(skin, Txt.NAME_TITLE);
        boolean named = !name.isEmpty();
        var field = new CleanField(skin, name, PlayerNames::clean, text -> refusal = null);
        page(named ? Txt.NAME_HINT_BACK : Txt.NAME_HINT).add(field);
        enter(() -> {
            if (field.getText().isEmpty()) {
                refusal = Text.get(Txt.MENU_NAME_REQUIRED);
                return;
            }
            keep.accept(field.getText());
            done.run();
        });
        if (named) key(Keys.ESCAPE, done);
        message(() -> refusal);
    }
}
