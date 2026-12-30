package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.server.save.VitalsData;

/**
 * A player in a started game: its id, which says who it is, its name from the {@link Room}, the {@link HeroSheet} of the hero it plays, which
 * outlives each body and each {@link Match}, that hero's body in the party's match, null before it entered one, and
 * its {@link Grave} once it died outside the lobby. Where it is needs no field: the party travels together, so every
 * player is in the one match {@link Matches} keeps.
 */
final class Player {
    /**
     * Its id in this game ({@link Room#join}), which says whose the hero is.
     */
    final String uid;
    /**
     * What it is called now, for display only; a player may come back under another name.
     */
    String name;
    final HeroSheet sheet;
    Entity hero;
    /**
     * How many bodies its hero had so far, which is also the number of the latest one
     * ({@link io.github.asdru22.fridium.net.Protocol.Welcome#body}).
     */
    int bodies;
    /**
     * Where the hero died outside the lobby, or null while it lives: a dead hero gets no body, not even in the lobby,
     * and its player watches the others.
     */
    Grave grave;
    /**
     * Whether its grave went with the depth the party left ({@link Party#reached}) and its hero is still to come back,
     * when the player next enters a level.
     */
    boolean respawning;
    /**
     * How its last body was when it left its level, for the next one to start from; null to start full, and while
     * there is a body, which {@link #vitalsNow} reads instead.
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
