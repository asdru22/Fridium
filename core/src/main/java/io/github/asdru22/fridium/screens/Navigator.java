package io.github.asdru22.fridium.screens;

import com.badlogic.gdx.Screen;
import io.github.asdru22.fridium.client.Session;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.server.save.GameSave;

/**
 * Where a screen can send the player next: it asks for a place, and never makes the next screen itself.
 */
public interface Navigator {
    /**
     * Leaves for where a game or the editor ends, usually the menu, which shows {@code message} if not null.
     */
    void showMenu(String message);

    /**
     * Whether {@code screen} is the one the player sees: not any more once it sent the player on.
     */
    boolean shows(Screen screen);

    /**
     * Lets the player type its name, then goes on to {@code done}.
     */
    void askName(Runnable done);

    /**
     * Shows the options, which go back to the menu. Only these, not the options over a game, change the name.
     */
    void options();

    /**
     * Lets {@code name} choose between a new game and a saved one, then hosts it.
     */
    void chooseGame(String name);

    /**
     * Hosts a game as {@code name}, the one {@code save} kept or a new one when it is null. Back to the menu with the
     * reason if that fails.
     */
    void host(String name, GameSave save);

    /**
     * Lets {@code name} say which game to join.
     */
    void findGames(String name);

    /**
     * Sits down as {@code name} in the room of the game {@code session} just joined, taking it over.
     */
    void join(String name, Session session);

    /**
     * Plays {@code level} as {@code hero} in {@code session}, which the game takes over.
     */
    void play(Session session, Level level, HeroClass hero);

    /**
     * Opens the saved map {@code map} in creative mode, or a new map when it is null.
     */
    void create(String map);

    /**
     * Plays {@code level}, the map {@code from} is editing, alone as {@code hero}. Leaving that game goes back to
     * {@code from} as it was left.
     */
    void playFromCreative(CreativeScreen from, Level level, HeroClass hero);
}
