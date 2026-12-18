package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.level.MarkerKind;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * A fight: a few mobs from the depth's pools ({@link DepthMobs}), more the deeper the room.
 */
final class Fight implements Content {
    /**
     * Mobs in a fight at depth 1, at least and at most.
     */
    static final int MIN_MOBS = 2, MAX_MOBS = 3;
    /**
     * Depths between two extra mobs.
     */
    static final int DEPTHS_PER_MOB = 2;
    /**
     * Most mobs in one fight, however deep.
     */
    static final int MOST_MOBS = 8;

    @Override
    public String id() {
        return "fight";
    }

    @Override
    public List<Piece> pieces(RoomId room, SplittableRandom rng) {
        int count = Math.min(MOST_MOBS,
            rng.nextInt(MIN_MOBS, MAX_MOBS + 1) + (room.depth() - 1) / DEPTHS_PER_MOB);
        var pools = DepthMobs.pools(room.depth());
        var pieces = new ArrayList<Piece>(count);
        for (int i = 0; i < count; i++)
            pieces.add(Piece.mob(pools.get(rng.nextInt(pools.size()))));
        return pieces;
    }

    @Override
    public boolean in(Level level) {
        return !level.markers(MarkerKind.MOB).isEmpty();
    }
}
