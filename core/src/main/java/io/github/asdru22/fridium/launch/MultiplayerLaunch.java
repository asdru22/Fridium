package io.github.asdru22.fridium.launch;

import io.github.asdru22.fridium.Main;
import io.github.asdru22.fridium.screens.MenuScreen;

/**
 * The default: name, then host or join, then the room and the lobby.
 */
public final class MultiplayerLaunch implements LaunchMode {
    @Override
    public void menu(Main main, String message) {
        main.switchTo(new MenuScreen(main, main.kit(), message));
    }
}
