package io.github.asdru22.fridium.client;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameWindowTest {
    private final Settings settings = new Settings();

    @Test
    void packagedGameOpensFullscreenUntilThePlayerChoosesAWindow() {
        assertTrue(GameWindow.opensFullscreen(settings, true));
        settings.fullscreen = false;
        var store = new MemorySettingsStore();
        store.save(settings);
        assertFalse(GameWindow.opensFullscreen(store.load(), true));
    }

    @Test
    void gameNotLaunchedFullscreenAlwaysOpensInAWindow() {
        assertFalse(GameWindow.opensFullscreen(settings, false));
    }
}
