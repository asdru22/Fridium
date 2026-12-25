package io.github.asdru22.fridium.launch;

import io.github.asdru22.fridium.Main;
import io.github.asdru22.fridium.screens.CreativeMenuScreen;

/**
 * Creative mode only, for building maps: no playing.
 */
public final class CreativeLaunch implements LaunchMode {
    @Override
    public void menu(Main main, String message) {
        main.switchTo(new CreativeMenuScreen(main, main.skin(), message));
    }
}
