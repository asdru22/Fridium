package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.route.ContentKind;
import io.github.asdru22.fridium.level.BossMarkers;

import java.util.List;
import java.util.SplittableRandom;

/**
 * The boss of the room's zone ({@link io.github.asdru22.fridium.content.route.ZoneDef#boss}).
 */
final class Boss implements Content {
    @Override
    public ContentKind kind() {
        return ContentKind.BOSS;
    }

    @Override
    public List<Cluster> clusters(RoomRequest request, SplittableRandom rng) {
        return List.of(Cluster.of(Piece.mob(request.zone().boss())));
    }

    @Override
    public boolean in(Level level) {
        return !BossMarkers.of(level).isEmpty();
    }
}
