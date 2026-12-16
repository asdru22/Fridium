package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.ecs.Entity;

/**
 * A player in a started game: its name from the {@link Room}, the {@link HeroSheet} of the hero it plays, which
 * outlives each body and each {@link Match}, that hero's body in the current match, null before it entered one, and
 * its {@link Grave} once it died outside the lobby.
 */
final class Player {
    final String name;
    final HeroSheet sheet;
    Entity hero;
    /**
     * Where the hero died outside the lobby, or null while it lives: a dead hero gets no body, not even in the lobby,
     * and its player watches the others.
     */
    Grave grave;

    Player(String name, HeroSheet sheet) {
        this(name, sheet, null);
    }

    Player(String name, HeroSheet sheet, Grave grave) {
        this.name = name;
        this.sheet = sheet;
        this.grave = grave;
    }

    boolean dead() {
        return grave != null;
    }
}
