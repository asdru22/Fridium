package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.level.MapFiles;

/**
 * How the level a {@link Match} plays differs from others.
 *
 * @param respawns       a hero that dies comes back at once, and gets no grave
 * @param timeStopped    time stands still for heroes: no cooldown, effect or mana moves
 * @param recorded       what happens counts for the game's {@link GameRecord}, its length too
 * @param keepsDrops     an item on the ground stays there until somebody takes it, in saves too; where not, none may be
 *                       dropped, as it would be lost
 * @param spentOnceBegun nothing of the map spawns once the run began
 * @param awaitsAway     doors wait for every away player whose hero lives, as the party gathers here
 */
record LevelRules(boolean respawns, boolean timeStopped, boolean recorded, boolean keepsDrops,
                  boolean spentOnceBegun, boolean awaitsAway) {
    /**
     * A room of the run, or a playtested map.
     */
    static final LevelRules RUN = new LevelRules(false, false, true, true, false, false);
    /**
     * The waiting room of a new game, before the run begins: time flows for heroes, so mana refills and cooldowns run
     * while the party tries its heroes out.
     */
    static final LevelRules NEW_LOBBY = new LevelRules(true, false, false, false, true, true);
    /**
     * The waiting room of a game whose run began, as players rejoin it: time stands still, so every hero walks back
     * into the run as it left.
     */
    static final LevelRules LOBBY = new LevelRules(true, true, false, false, true, true);

    /**
     * The rules of the level the game starts on, loaded from the map with id {@code map} (null for one only in memory),
     * for a game whose run {@code begun} or not.
     */
    static LevelRules of(String map, boolean begun) {
        if (!MapFiles.LOBBY.equals(map)) return RUN;
        return begun ? LOBBY : NEW_LOBBY;
    }
}
