package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.content.route.ContentKind;
import io.github.asdru22.fridium.content.route.RouteTuning;
import io.github.asdru22.fridium.content.route.RouteTunings;
import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.level.MarkerKind;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * A fight: a few mobs from the depth's pools, more the deeper the room, as its {@link RouteTuning} says.
 */
final class Fight implements Content {
    @Override
    public ContentKind kind() {
        return ContentKind.FIGHT;
    }

    @Override
    public List<Piece> pieces(RoomId room, SplittableRandom rng) {
        var tuning = RouteTunings.of(room.depth());
        var size = tuning.fight();
        int count = Math.min(size.most(),
            rng.nextInt(size.min(), size.max() + 1) + (room.depth() - 1) / size.depthsPerMob());
        var pools = tuning.mobs();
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
