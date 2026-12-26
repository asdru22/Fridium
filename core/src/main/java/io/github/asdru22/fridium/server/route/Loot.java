package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.content.route.ContentKind;

import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.level.MarkerKind;

import java.util.List;
import java.util.SplittableRandom;

/**
 * Loot: one chest, as good as the room's kind and depth make it ({@link RoomRequest#chest}).
 */
final class Loot implements Content {
    @Override
    public ContentKind kind() {
        return ContentKind.LOOT;
    }

    @Override
    public List<Cluster> clusters(RoomRequest request, SplittableRandom rng) {
        return List.of(Cluster.of(Piece.chest(request.chest())));
    }

    @Override
    public boolean in(Level level) {
        return !level.markers(MarkerKind.CHEST).isEmpty();
    }
}
