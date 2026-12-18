package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.level.MapFiles;

/**
 * How the level a {@link Match} plays differs from others.
 *
 * @param respawns       a hero that dies comes back at once, and gets no grave
 * @param timeStopped    time stands still for heroes: no cooldown, effect or mana moves
 * @param recorded       what happens counts for the game's {@link GameRecord}, its length too
 * @param spentOnceBegun nothing of the map spawns once the run began
 * @param awaitsAway     doors wait for every away player whose hero lives, as the party gathers here
 */
record LevelRules(boolean respawns, boolean timeStopped, boolean recorded, boolean spentOnceBegun, boolean awaitsAway) {
    /**
     * A room of the run, or a playtested map.
     */
    static final LevelRules RUN = new LevelRules(false, false, true, false, false);
    /**
     * The waiting room before the run.
     */
    static final LevelRules LOBBY = new LevelRules(true, true, false, true, true);

    /**
     * The rules of the level the game starts on, loaded from the map with id {@code map} (null for one only in memory).
     */
    static LevelRules of(String map) {
        return MapFiles.LOBBY.equals(map) ? LOBBY : RUN;
    }
}
