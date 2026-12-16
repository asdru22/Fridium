package io.github.asdru22.fridium.server.save;

import io.github.asdru22.fridium.net.Protocol;

/**
 * One game as its host keeps it between sessions: every hero of the party, where the party got to, and the game's
 * statistics so far. Ids only, plain fields for the JSON reader. Not kept: bodies, health, mana, effects, cooldowns,
 * pets, totems and anything lying in a level, so a level starts fresh when the party comes back to it.
 */
public final class GameSave {
    /**
     * Format of this class; a save with an older one can be migrated when read.
     */
    public static final int VERSION = 2;

    public int version = VERSION;
    /**
     * Name of its file, without extension.
     */
    public String id;
    /**
     * When it was made and when it was last written, in milliseconds since the epoch.
     */
    public long created, played;
    /**
     * Id of the last map the host reached outside the lobby, null while it never left the lobby: the lobby's door
     * leads back there. Version 1, before players went through doors on their own, kept only this, for every hero.
     */
    public String level;
    /**
     * Every hero, in the order its player first joined.
     */
    public SavedHero[] heroes = new SavedHero[0];
    /**
     * Seconds the game lasted outside the lobby.
     */
    public float seconds;

    /**
     * One player's hero.
     */
    public static final class SavedHero {
        /**
         * The player's name, which brings the hero back when that player joins under it again (case ignored).
         */
        public String name;
        public HeroSheetData sheet;
        /**
         * Where the hero died, or null while it lives.
         */
        public SavedGrave grave;
        /**
         * The player's statistics so far.
         */
        public Protocol.PlayerSummary totals;
        /**
         * Id of the last map this hero reached outside the lobby, or null (always null in version 1).
         */
        public String level;
    }

    /**
     * Where a dead hero fell: a map id and a point in tile space.
     */
    public static final class SavedGrave {
        public String map;
        public float f, g, h;
    }
}
