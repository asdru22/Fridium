package io.github.asdru22.fridium.launch;

import io.github.asdru22.fridium.Main;
import io.github.asdru22.fridium.screens.MenuScreen;
import io.github.asdru22.fridium.server.HeroPreset;

/**
 * The default: the player's name the first time, then host or join, then the room and the lobby.
 * A game this player hosts starts every hero from {@code preset}, or basic when it is null.
 */
public record MultiplayerLaunch(HeroPreset preset) implements LaunchMode {
    @Override
    public void menu(Main main, String message) {
        if (main.lastName().isEmpty()) main.askName(() -> menu(main, message));
        else main.switchTo(new MenuScreen(main, main.skin(), message));
    }
}
