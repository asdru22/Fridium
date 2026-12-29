package io.github.asdru22.fridium.server.save;

import io.github.asdru22.fridium.content.route.RoomId;


/**
 * One game as its host keeps it between sessions: every hero of the party, where the party got to, each room of the
 * depth as the party left it (what it did there for good, living mobs, loot on the floor), and the game's statistics
 * so far. Ids only, plain fields for the JSON reader. Heroes and rooms are one file on purpose: after a crash both go
 * back to the same moment. Not kept: where heroes stood, pets, totems, projectiles, effects and aggro of mobs.
 */
public final class GameSave {
    /**
     * Format of this class; a save with another one is refused.
     */
    public static final int VERSION = 13;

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
         * Whether the hero's grave went with a depth left behind and it comes back when its player next enters.
         */
        public boolean respawning;
        /**
         * The player's statistics so far.
         */
        public SavedTotals totals;
    }

    /**
     * One room: what the party did there for good, and what lived and lay in it; how the room is built says everything
     * else.
     */
    public static final class SavedRoom {
        public SavedRoomId room;
        /**
         * What built the room's level ({@link io.github.asdru22.fridium.server.route.BuiltRoom#pin}), or null for one
         * not built yet. A room is rebuilt from it; if it is gone or changed, the rest of this is dropped, as its
         * tiles would name other things.
         */
        public String source;
        /**
         * Tiles of the markers whose mob was killed or whose item was taken.
         */
        public SavedTile[] used = new SavedTile[0];
        public SavedChest[] chests = new SavedChest[0];
        public SavedCampfire[] campfires = new SavedCampfire[0];
        /**
         * Times enchantment offers were rolled here ({@link io.github.asdru22.fridium.server.save.SavedItem#offers}).
         */
        public int offerRolls;
        /**
         * What each merchant of the room sells, once the party reached the room.
         */
        public SavedStock[] stocks = new SavedStock[0];
        /**
         * Tiles of the level that changed while it was played, each once, as it was last.
         */
        public SavedTileChange[] changes = new SavedTileChange[0];
        /**
         * What lived and lay in the room when it was saved, or null for a room the party never entered: its markers
         * say what is there.
         */
        public SavedContents contents;
    }

    /**
     * The living mobs and floor loot of a room.
     */
    public static final class SavedContents {
        public SavedMob[] mobs = new SavedMob[0];
        public SavedLoot[] loot = new SavedLoot[0];
    }

    /**
     * A living mob of the map: the tile of the marker it came from, which says which mob it is, where it stood in tile
     * space, and its share of its max health.
     */
    public static final class SavedMob {
        public SavedTile marker;
        public float f, g, h;
        public double health;
    }

    /**
     * An item or coin pile on the floor, where it lay in tile space.
     */
    public static final class SavedLoot {
        /**
         * The tile of the item marker it came from, or null for one that came from no marker.
         */
        public SavedTile marker;
        public float f, g, h;
        /**
         * The item, or null for coins.
         */
        public SavedItem item;
        public int coins;
        /**
         * The id of the only player who sees and takes it, or null for anyone.
         */
        public String owner;
    }

    /**
     * A {@link io.github.asdru22.fridium.content.route.RoomId}.
     */
    public static final class SavedRoomId {
        public int depth, branch, index;

        public static SavedRoomId of(RoomId room) {
            var saved = new SavedRoomId();
            saved.depth = room.depth();
            saved.branch = room.branch();
            saved.index = room.index();
            return saved;
        }

        /**
         * The room {@code saved} names.
         *
         * @throws IllegalArgumentException if it is missing or names no room
         */
        public static RoomId toRoom(SavedRoomId saved) {
            if (saved == null) throw new IllegalArgumentException("no room");
            return new RoomId(saved.depth, saved.branch, saved.index);
        }
    }

    public static final class SavedTile {
        public int f, g;
    }

    /**
     * A {@link io.github.asdru22.fridium.content.level.TileChange}.
     */
    public static final class SavedTileChange {
        public int f, g;
        /**
         * Ids of its blocks, bottom first, separated by spaces; "" for a hole.
         */
        public String blocks;
        /**
         * Id of its decoration, or null.
         */
        public String deco;
    }

    /**
     * An opened chest: the tile of its marker, and the ids of the players who opened it.
     */
    public static final class SavedChest {
        public int f, g;
        public String[] openedBy = new String[0];
    }

    /**
     * What a merchant sells: the tile of its marker, the id of the item in each entry, and whether that was sold.
     */
    public static final class SavedStock {
        public int f, g;
        public SavedItem[] items = new SavedItem[0];
        public boolean[] sold = new boolean[0];
    }

    /**
     * A used campfire: the tile of its marker, and the ids of the players whose heroes it healed.
     */
    public static final class SavedCampfire {
        public int f, g;
        public String[] usedBy = new String[0];
    }

    /**
     * Where a dead hero fell: a room and a point in tile space.
     */
    public static final class SavedGrave {
        public SavedRoomId room;
        public float f, g, h;
    }
}
