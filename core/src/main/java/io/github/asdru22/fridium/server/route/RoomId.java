package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.random.Seeds;
import io.github.asdru22.fridium.server.save.GameSave;

/**
 * Names one room of a run: its depth (1 = the first past the lobby, which is no room), its branch (0 = the spine) and
 * its place in the branch (0 = the spine room itself, 1 = the first room of a side branch). The spine room is the only
 * room of branch 0. A room's rolls follow from {@link #seed}, so it is built the same way on every visit.
 */
public record RoomId(int depth, int branch, int index) {
    public RoomId {
        if (depth < 1) throw new IllegalArgumentException("depth " + depth + " below 1");
        if (branch < 0 || index < 0) throw new IllegalArgumentException("branch " + branch + ", index " + index);
        if ((branch == 0) != (index == 0))
            throw new IllegalArgumentException("index 0 is the spine room, and only it: branch " + branch
                + ", index " + index);
    }

    /**
     * The spine room of {@code depth}.
     */
    public static RoomId spine(int depth) {
        return new RoomId(depth, 0, 0);
    }

    public boolean spine() {
        return branch == 0;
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
