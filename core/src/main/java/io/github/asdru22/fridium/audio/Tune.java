package io.github.asdru22.fridium.audio;

/**
 * A track of music, looped for as long as the {@link Mood} asks for it.
 */
public enum Tune {
    /**
     * Relaxed, for everything outside a game. Written by {@code tools/make_menu_music.py}.
     */
    MENU("music/menu.ogg"),
    /**
     * For the levels, from the lobby on. By Komiku, public domain (CC0).
     */
    GAME("Komiku - Road 4 Fight.ogg");

    /**
     * Its file in the assets.
     */
    public final String file;

    Tune(String file) {
        this.file = file;
    }
}
