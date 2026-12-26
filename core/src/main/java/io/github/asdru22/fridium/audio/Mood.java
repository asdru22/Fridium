package io.github.asdru22.fridium.audio;

import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.level.MarkerKind;

/**
 * How present the music is.
 */
public enum Mood {
    /**
     * In the background: menus, and levels without a foe, such as the lobby.
     */
    CALM(0.5f),
    /**
     * Where there are foes to fight.
     */
    FIGHT(1);

    /**
     * What to multiply the music's samples by.
     */
    final float gain;

    Mood(float gain) {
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
