package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.content.route.ContentKind;

import java.util.List;
import java.util.SplittableRandom;

/**
 * Rest before a boss: one campfire ({@link io.github.asdru22.fridium.entities.Campfire}).
 */
final class Rest implements Content {
    @Override
    public ContentKind kind() {
        return ContentKind.CAMPFIRE;
    }

    @Override
    public List<Cluster> clusters(RoomRequest request, SplittableRandom rng) {
        return List.of(Cluster.of(new Piece(MarkerKind.CAMPFIRE, null, null, false)));
    }

    @Override
    public boolean in(Level level) {
        return !level.markers(MarkerKind.CAMPFIRE).isEmpty();
    }
}
