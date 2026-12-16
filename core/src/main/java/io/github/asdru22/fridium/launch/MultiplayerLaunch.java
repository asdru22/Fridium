package io.github.asdru22.fridium.launch;

import io.github.asdru22.fridium.Main;
import io.github.asdru22.fridium.screens.MenuScreen;
import io.github.asdru22.fridium.server.HeroPreset;

/**
 * The default: name, then host or join, then the room and the lobby.
 * A game this player hosts starts every hero from {@code preset}, or basic when it is null.
 */
public record MultiplayerLaunch(HeroPreset preset) implements LaunchMode {
    @Override
    public void menu(Main main, String message) {
        main.switchTo(new MenuScreen(main, main.kit(), message));
    }
}
