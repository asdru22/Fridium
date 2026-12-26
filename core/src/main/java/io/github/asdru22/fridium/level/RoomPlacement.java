package io.github.asdru22.fridium.level;

import java.util.Set;

/**
 * Where in a run a hand-made map may go: its {@code room} block ({@link LevelFormat}). Only a zone's special rooms are
 * hand-made ({@link Slot}); every other one is generated. It is data about the run, not
 * about the map's tiles, so it sits beside the {@link io.github.asdru22.fridium.Level} rather than in it. What the map
 * holds is not said here: its markers say it.
 *
 * @param from   shallowest depth of the run it may be used at, from 1
 * @param to     deepest, or {@link #NO_LIMIT} for every depth from {@code from} on
 * @param weight chance of being picked against the other maps that fit a room, at least 1
 */
public record RoomPlacement(Slot slot, int from, int to, int weight) {
    /**
     * {@link #to} of a map with no deepest depth.
     */
    public static final int NO_LIMIT = 0;

    public RoomPlacement {
        if (slot == null) throw new IllegalArgumentException("A room needs a slot");
        if (from < 1) throw new IllegalArgumentException("room from depth " + from + " below 1");
        if (to != NO_LIMIT && to < from)
            throw new IllegalArgumentException("room to depth " + to + " below its from depth " + from);
        if (weight < 1) throw new IllegalArgumentException("room weight " + weight + " below 1");
    }

    /**
     * Whether the map may be the room {@code slot} of {@code depth}.
     */
    public boolean allows(int depth, Slot slot) {
        return this.slot == slot && depth >= from && (to == NO_LIMIT || depth <= to);
    }

    /**
     * Which room of a zone's last depth a map may be.
     */
    public enum Slot {
        /**
         * The room with the campfire, before the boss's.
         */
        CAMPFIRE("campfire"),
        /**
         * The boss's room.
         */
        BOSS("boss");

        /**
         * What older maps name: rooms that are always generated now.
         */
        private static final Set<String> RETIRED = Set.of("spine", "branch", "any");

        /**
         * Name in map files and the editor.
         */
        public final String id;

        Slot(String id) {
            this.id = id;
        }

        /**
         * Whether {@code id} is a slot of older maps that no room of the run has any more.
         */
        public static boolean retired(String id) {
            return id != null && RETIRED.contains(id);
        }

        /**
         * @throws IllegalArgumentException if there is no slot {@code id}
         */
        public static Slot byId(String id) {
            for (var slot : values()) if (slot.id.equals(id)) return slot;
            throw new IllegalArgumentException("No room slot " + id);
        }
    }
}
