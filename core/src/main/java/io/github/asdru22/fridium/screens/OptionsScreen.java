package io.github.asdru22.fridium.screens;

import com.badlogic.gdx.Input.Keys;
import io.github.asdru22.fridium.Main;
import io.github.asdru22.fridium.audio.SoundBoard;
import io.github.asdru22.fridium.client.Controls;
import io.github.asdru22.fridium.client.GameWindow;
import io.github.asdru22.fridium.client.Settings;
import io.github.asdru22.fridium.client.SettingsStore;
import io.github.asdru22.fridium.ui.OptionsPanel;
import io.github.asdru22.fridium.ui.stage.MenuStage;
import io.github.asdru22.fridium.ui.stage.UiSkin;

/**
 * The {@link OptionsPanel} opened from the menu; its back row or Escape steps up a page, then returns there.
 */
public final class OptionsScreen extends MenuStage {
    public OptionsScreen(Main main, UiSkin skin, SoundBoard sounds, Settings settings, SettingsStore store,
                         Controls controls, GameWindow window) {
        super(skin, null, true);
        var panel = new OptionsPanel(skin, sounds, settings, store, controls, window, false, () -> main.askName(main::options),
            () -> main.showMenu(null));
        page(null).add(panel).grow();
        key(Keys.ESCAPE, panel::back);
        panel.open();
    }
}
