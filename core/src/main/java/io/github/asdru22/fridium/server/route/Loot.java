package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.content.loot.LootTiers;
import io.github.asdru22.fridium.content.route.ContentKind;

import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.level.MarkerKind;

import java.util.List;
import java.util.SplittableRandom;

/**
 * Loot: one chest, of the depth's tier ({@link LootTiers}). Later, a shop.
 */
final class Loot implements Content {
    @Override
    public ContentKind kind() {
        return ContentKind.LOOT;
    }

    @Override
    public List<Cluster> clusters(RoomId room, SplittableRandom rng) {
        return List.of(Cluster.of(Piece.chest(LootTiers.of(room.depth()).chest())));
    }

    @Override
    public boolean in(Level level) {
        return !level.markers(MarkerKind.CHEST).isEmpty();
    }
}
