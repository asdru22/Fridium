package io.github.asdru22.fridium.launch;

import io.github.asdru22.fridium.screens.CreativeMenuScreen;

/**
 * Creative mode only, for building maps: no playing.
 */
public final class CreativeLaunch implements LaunchMode {
    @Override
    public void menu(GameShell shell, String message) {
        shell.switchTo(new CreativeMenuScreen(shell, shell.skin(), message));
    }
}
