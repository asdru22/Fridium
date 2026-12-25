package io.github.asdru22.fridium.client;

import com.badlogic.gdx.Gdx;

/**
 * The game's window, which the options switch between filling the screen and not. The launcher opens it as
 * {@link #opensFullscreen} says.
 */
public final class GameWindow {
    /**
     * Its size in pixels when it does not fill the screen, until the player resizes it.
     */
    public static final int WIDTH = 720, HEIGHT = 630;

    private final Settings settings;
    private final boolean remembers;
    /**
     * Its size when it last did not fill the screen.
     */
    private int width = WIDTH, height = HEIGHT;

    /**
     * {@code remembers} says whether switching changes {@code settings}, for the next time the game opens. False for a
     * game that always opens in a window: what it does must not change how the packaged game, whose settings are the
     * same file, opens.
     */
    public GameWindow(Settings settings, boolean remembers) {
        this.settings = settings;
        this.remembers = remembers;
    }

    /**
     * Whether the game opens filling the screen: only when launched so ({@code allowed}), and unless the player chose a
     * window.
     */
    public static boolean opensFullscreen(Settings settings, boolean allowed) {
        return allowed && settings.fullscreen;
    }

    public boolean fullscreen() {
        return Gdx.graphics.isFullscreen();
    }

    /**
     * Fills the screen, or goes back to a window as large as before. Saving the settings is the caller's job.
     */
    public void toggle() {
        boolean fill = !fullscreen();
        if (fill) {
            width = Gdx.graphics.getWidth();
            height = Gdx.graphics.getHeight();
            Gdx.graphics.setFullscreenMode(Gdx.graphics.getDisplayMode());
        } else {
            Gdx.graphics.setWindowedMode(width, height);
        }
        if (remembers) settings.fullscreen = fill;
    }
}
