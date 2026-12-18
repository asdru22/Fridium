package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.level.MarkerKind;

import java.util.List;
import java.util.SplittableRandom;

/**
 * Loot: one chest. Later, a shop.
 */
final class Loot implements Content {
    @Override
    public String id() {
        return "loot";
    }

    @Override
    public List<Piece> pieces(RoomId room, SplittableRandom rng) {
        return List.of(new Piece(MarkerKind.CHEST));
    }

    @Override
    public boolean in(Level level) {
        return !level.markers(MarkerKind.CHEST).isEmpty();
    }
}
