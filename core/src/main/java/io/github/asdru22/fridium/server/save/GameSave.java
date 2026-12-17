package io.github.asdru22.fridium.server.save;

import io.github.asdru22.fridium.net.Protocol;

/**
 * One game as its host keeps it between sessions: every hero of the party, where the party got to, what it did
 * for good on each level, and the game's statistics so far. Ids only, plain fields for the JSON reader. Heroes and
 * levels are one file on purpose: after a crash both go back to the same moment. Not kept: where heroes stood, pets,
 * totems, hurt mobs and loot lying in a level.
 */
public final class GameSave {
    /**
     * Format of this class; a save with an older one can be migrated when read.
     */
    public static final int VERSION = 3;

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
     * Decides every roll that must come out the same when the party comes back. Version 3; older saves get one from
     * {@link #created}.
     */
    public long seed;
    /**
     * Every level the party changed. Version 3; in older saves every level is untouched.
     */
    public SavedLevel[] levels = new SavedLevel[0];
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
         * Its player's id in this game, which brings the hero back when a player holding it joins, whatever it is
         * called then. Null in a save from before version 3: the first player to join under {@link #name} gets the
         * hero.
         */
        public String uid;
        /**
         * What the player was last called.
         */
        public String name;
        public HeroSheetData sheet;
        /**
         * Where the hero died, or null while it lives.
         */
        public SavedGrave grave;
        /**
         * The hero's health, mana, cooldowns and effects, or null if it starts full, is dead, or the save is older
         * than version 3.
         */
        public VitalsData vitals;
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
     * What the party did for good on one map; the map itself says everything else.
     */
    public static final class SavedLevel {
        public String map;
        /**
         * Tiles of the markers whose mob was killed or whose item was taken.
         */
        public SavedTile[] used = new SavedTile[0];
        public SavedChest[] chests = new SavedChest[0];
    }

    public static final class SavedTile {
        public int f, g;
    }

    /**
     * An opened chest: the tile of its marker, and the ids of the players who opened it.
     */
    public static final class SavedChest {
        public int f, g;
        public String[] openedBy = new String[0];
    }

    /**
     * Where a dead hero fell: a map id and a point in tile space.
     */
    public static final class SavedGrave {
        public String map;
        public float f, g, h;
    }
}
