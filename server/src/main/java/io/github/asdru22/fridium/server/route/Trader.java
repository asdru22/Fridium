package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.npcs.NpcDef;
import io.github.asdru22.fridium.content.props.Props;
import io.github.asdru22.fridium.content.route.ContentKind;

import java.util.List;
import java.util.Optional;
import java.util.SplittableRandom;

/**
 * An NPC, such as the merchant.
 *
 * @param kind what tuning calls it
 * @param who  who stands there
 */
record Trader(ContentKind kind, NpcDef who) implements Content {
    @Override
    public List<Cluster> clusters(RoomRequest request, SplittableRandom rng) {
        return List.of(Cluster.of(Piece.prop(Props.NPC, who.id())));
    }

    @Override
    public Optional<NpcDef> npc() {
        return Optional.of(who);
    }

    @Override
    public boolean in(Level level) {
        return level.props(Props.NPC).stream().anyMatch(at -> who.id().equals(at.ref()));
    }
}
