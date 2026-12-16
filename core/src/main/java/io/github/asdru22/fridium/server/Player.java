package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.ecs.Entity;

/**
 * A player in a started game: its name from the {@link Room}, the {@link HeroSheet} of the hero it plays, which
 * outlives each body and each {@link Match}, that hero's body in its current match, null before it entered one, the
 * map it is on and the last level it reached, and its {@link Grave} once it died outside the lobby. Players go
 * through doors on their own, so each may be on another map.
 */
final class Player {
    final String name;
    final HeroSheet sheet;
    Entity hero;
    /**
     * Id of the map whose {@link Match} the player was last in, null before it entered one (or for a map only in
     * memory): a player coming back to the game returns there.
     */
    String map;
    /**
     * Id of the last map the player reached outside the lobby, or null: the lobby's door leads the host back there.
     */
    String level;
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
