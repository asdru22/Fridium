package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.loot.LootTables;
import io.github.asdru22.fridium.content.props.Props;
import io.github.asdru22.fridium.content.route.ContentKind;


import java.util.List;
import java.util.SplittableRandom;

/**
 * Loot: one chest, as good as the room's kind and zone make it ({@link RoomRequest#chest}).
 */
final class Loot implements Content {
    @Override
    public ContentKind kind() {
        return ContentKind.LOOT;
    }

    @Override
    public List<Cluster> clusters(RoomRequest request, SplittableRandom rng) {
        return List.of(Cluster.of(Piece.prop(Props.CHEST, LootTables.id(request.chest()))));
    }

    @Override
    public boolean in(Level level) {
        return !level.props(Props.CHEST).isEmpty();
    }
}
