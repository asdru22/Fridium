package io.github.asdru22.fridium.audio;

import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.MarkerKind;

/**
 * Which music plays, and how present it is.
 */
public enum Mood {
    /**
     * Outside a game: menus, the room where heroes are picked, the summary, the editor.
     */
    MENU(Tune.MENU, 0.6f),
    /**
     * In the background: levels without a foe, such as the lobby.
     */
    CALM(Tune.GAME, 0.5f),
    /**
     * Where there are foes to fight.
     */
    FIGHT(Tune.GAME, 1);

    final Tune tune;
    /**
     * What to multiply the music's samples by.
     */
    final float gain;

    Mood(Tune tune, float gain) {
        this.tune = tune;
        this.gain = gain;
    }

    /**
     * The mood of playing {@code level}. A mob that never strikes, such as a training dummy, is no foe.
     */
    public static Mood of(Level level) {
        return level.markers(MarkerKind.MOB).stream()
            .flatMap(marker -> level.pool(marker.ref()).entries().stream())
            .anyMatch(entry -> entry.enemy().strike() != null) ? FIGHT : CALM;
    }
}
