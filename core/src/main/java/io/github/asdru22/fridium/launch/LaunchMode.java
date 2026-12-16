package io.github.asdru22.fridium.launch;

import io.github.asdru22.fridium.Main;
import io.github.asdru22.fridium.server.HeroPreset;

/**
 * What the game opens as, picked by JVM properties ({@link LaunchModes#parse}): the multiplayer menu by default,
 * creative mode, or a single map played alone. Decides the first screen and where the player goes when a game or the
 * editor ends.
 */
public interface LaunchMode {
    /**
     * Opens the first screen.
     */
    default void start(Main main) {
        menu(main, null);
    }

    /**
     * Goes where a game or the editor ends, saying why if {@code message} is not null.
     */
    void menu(Main main, String message);

    /**
     * The preset every hero of a game hosted in this mode starts from, or null for a basic start.
     */
    default HeroPreset preset() {
        return null;
    }
}
