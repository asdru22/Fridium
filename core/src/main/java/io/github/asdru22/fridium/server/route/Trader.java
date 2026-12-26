package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.content.npcs.NpcDef;
import io.github.asdru22.fridium.content.route.ContentKind;
import io.github.asdru22.fridium.level.MarkerKind;

import java.util.List;
import java.util.SplittableRandom;

/**
 * An NPC, such as the merchant.
 *
 * @param kind what tuning calls it
 * @param npc  who stands there
 */
record Trader(ContentKind kind, NpcDef npc) implements Content {
    @Override
    public List<Cluster> clusters(RoomId room, SplittableRandom rng) {
        return List.of(Cluster.of(Piece.npc(npc)));
    }

    @Override
    public boolean in(Level level) {
        return level.markers(MarkerKind.NPC).stream().anyMatch(at -> npc.id().equals(at.ref()));
    }
}
