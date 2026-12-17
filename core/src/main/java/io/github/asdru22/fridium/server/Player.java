package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.server.save.VitalsData;

/**
 * A player in a started game: its id, which says who it is, its name from the {@link Room}, the {@link HeroSheet} of the hero it plays, which
 * outlives each body and each {@link Match}, that hero's body in its current match, null before it entered one, the
 * map it is on and the last level it reached, and its {@link Grave} once it died outside the lobby. Players go
 * through doors on their own, so each may be on another map.
 */
final class Player {
    /**
     * Its id in this game ({@link Owner}); null for one from an older save that did not come back yet.
     */
    String uid;
    /**
     * What it is called now; a player may come back under another name.
     */
    String name;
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
    /**
     * How its last body was when it left its level, for the next one to start from; null to start full. While there is
     * a body, {@link #vitalsNow} knows better.
     */
    VitalsData vitals;

    Player(String uid, String name, HeroSheet sheet) {
        this(uid, name, sheet, null);
    }

    Player(String uid, String name, HeroSheet sheet, Grave grave) {
        this.uid = uid;
        this.name = name;
        this.sheet = sheet;
        this.grave = grave;
    }

    Owner owner() {
        return new Owner(uid, name);
    }

    /**
     * How the hero is now, or was when it last had a body; null for one that starts full or is dead.
     */
    VitalsData vitalsNow() {
        return hero == null ? vitals : VitalsData.of(hero);
    }

    boolean dead() {
        return grave != null;
    }
}
