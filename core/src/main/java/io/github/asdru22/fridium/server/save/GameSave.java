package io.github.asdru22.fridium.server.save;

import io.github.asdru22.fridium.net.Protocol;

/**
 * One game as its host keeps it between sessions: every hero of the party, where the party got to, what it did
 * for good in each room, and the game's statistics so far. Ids only, plain fields for the JSON reader. Heroes and
 * rooms are one file on purpose: after a crash both go back to the same moment. Not kept: where heroes stood, pets,
 * totems, hurt mobs and loot lying in a level.
 */
public final class GameSave {
    /**
     * Format of this class; a save with an older one is refused.
     */
    public static final int VERSION = 6;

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
     * The room the party last reached, null while it never left the lobby: the lobby's door leads back there.
     */
    public SavedRoomId room;
    /**
     * Decides every roll that must come out the same when the party comes back.
     */
    public long seed;
    /**
     * Every room the party reached, touched or not.
     */
    public SavedRoom[] rooms = new SavedRoom[0];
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
         * Its player's id in this game ({@link io.github.asdru22.fridium.server.Room#join}), which brings the hero back
         * when that player joins from the same computer, whatever it is called then.
         */
        public String uid;
        /**
         * What the player was last called, for display only.
         */
        public String name;
        public HeroSheetData sheet;
        /**
         * Where the hero died, or null while it lives.
         */
        public SavedGrave grave;
        /**
         * The hero's health, mana, cooldowns and effects, or null if it starts full or is dead.
         */
        public VitalsData vitals;
        /**
         * The player's statistics so far.
         */
        public Protocol.PlayerSummary totals;
    }

    /**
     * What the party did for good in one room; how the room is built says everything else.
     */
    public static final class SavedRoom {
        public SavedRoomId room;
        /**
         * Tiles of the markers whose mob was killed or whose item was taken.
         */
        public SavedTile[] used = new SavedTile[0];
        public SavedChest[] chests = new SavedChest[0];
    }

    /**
     * A {@link io.github.asdru22.fridium.server.route.RoomId}.
     */
    public static final class SavedRoomId {
        public int depth, branch, index;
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
     * Where a dead hero fell: a room and a point in tile space.
     */
    public static final class SavedGrave {
        public SavedRoomId room;
        public float f, g, h;
    }
}
