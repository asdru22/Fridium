package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.random.Seeds;
import io.github.asdru22.fridium.server.save.GameSave;

/**
 * Names one room of a run: its depth (1 = the first past the lobby, which is no room), its branch (0 = the spine) and
 * its place in the branch (0 = the spine room itself, 1 = the first room of a side branch). The spine of a depth is one
 * room, but in the last depth of a zone, where it is two: the campfire room is its spine room, and
 * {@link #boss the boss's room} has index 1. A room's rolls follow from {@link #seed}, so it is built the same way on
 * every visit.
 */
public record RoomId(int depth, int branch, int index) {
    /**
     * The place on the spine of the boss's room.
     */
    private static final int BOSS = 1;

    public RoomId {
        if (depth < 1) throw new IllegalArgumentException("depth " + depth + " below 1");
        if (branch < 0 || index < 0) throw new IllegalArgumentException("branch " + branch + ", index " + index);
        if (branch == 0 ? index > BOSS : index == 0)
            throw new IllegalArgumentException("index 0 is the spine room, 1 on the spine the boss's, and a branch starts"
                + " at 1: branch " + branch + ", index " + index);
    }

    /**
     * The spine room of {@code depth}.
     */
    public static RoomId spine(int depth) {
        return new RoomId(depth, 0, 0);
    }

    /**
     * The boss's room of {@code depth}, the last of its zone, behind the campfire room.
     */
    public static RoomId boss(int depth) {
        return new RoomId(depth, 0, BOSS);
    }

    /**
     * Whether it is on the way through the depth, in no side branch.
     */
    public boolean spine() {
        return branch == 0;
    }

    /**
     * Whether it is the boss's room.
     */
    public boolean boss() {
        return spine() && index == BOSS;
    }

    /**
     * Whether the party can never come back here once it is in {@code next}: a main exit is one-way, whether it leads to
     * the next depth or from the campfire room to the boss's room of the same one.
     */
    public boolean behind(RoomId next) {
        return depth < next.depth || depth == next.depth && next.boss() && !boss();
    }

    /**
     * The seed of this room under the game's {@code seed}.
     */
    public long seed(long seed) {
        return Seeds.of(seed, depth, branch, index);
    }

    /**
     * This room as a save keeps it.
     */
    public GameSave.SavedRoomId toSave() {
        var saved = new GameSave.SavedRoomId();
        saved.depth = depth;
        saved.branch = branch;
        saved.index = index;
        return saved;
    }

    /**
     * The room {@code saved} names.
     *
     * @throws IllegalArgumentException if it is missing or names no room
     */
    public static RoomId of(GameSave.SavedRoomId saved) {
        if (saved == null) throw new IllegalArgumentException("no room");
        return new RoomId(saved.depth, saved.branch, saved.index);
    }

    @Override
    public String toString() {
        return depth + "." + branch + "." + index;
    }
}
