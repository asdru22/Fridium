package io.github.asdru22.fridium.launch;

import io.github.asdru22.fridium.screens.splash.SplashScreen;
import io.github.asdru22.fridium.server.start.HeroPreset;

/**
 * What the game opens as, picked by JVM properties ({@link LaunchModes#parse}): the multiplayer menu by default,
 * creative mode, or a single map played alone. Decides the first screen and where the player goes when a game or the
 * editor ends.
 */
public interface LaunchMode {
    /**
     * Opens the first screen: the menu, after the splash screen unless {@link LaunchOptions#skipSplash}.
     */
    default void start(GameShell shell) {
        if (shell.launchOptions().skipSplash()) menu(shell, null);
        else shell.switchTo(new SplashScreen(shell.kit(), () -> menu(shell, null)));
    }

    /**
     * Goes where a game or the editor ends, saying why if {@code message} is not null.
     */
    void menu(GameShell shell, String message);

    /**
     * The preset every hero of a game hosted in this mode starts from, or null for a basic start.
     */
    default HeroPreset preset() {
        return null;
    }
}
