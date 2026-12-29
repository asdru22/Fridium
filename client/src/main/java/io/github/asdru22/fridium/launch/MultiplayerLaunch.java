package io.github.asdru22.fridium.launch;

import io.github.asdru22.fridium.screens.MenuScreen;
import io.github.asdru22.fridium.server.start.HeroPreset;

/**
 * The default: the player's name the first time, then host or join, then the room and the lobby.
 * A game this player hosts starts every hero from {@code preset}, or basic when it is null.
 */
public record MultiplayerLaunch(HeroPreset preset) implements LaunchMode {
    @Override
    public void menu(GameShell shell, String message) {
        if (shell.lastName().isEmpty()) shell.askName(() -> menu(shell, message));
        else shell.switchTo(new MenuScreen(shell, shell.skin(), shell.lastName(), message));
    }
}
