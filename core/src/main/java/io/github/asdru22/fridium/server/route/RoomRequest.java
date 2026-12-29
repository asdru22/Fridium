package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.content.loot.LootTable;
import io.github.asdru22.fridium.content.route.RoomId;
import io.github.asdru22.fridium.content.route.ZoneDepth;
import io.github.asdru22.fridium.content.route.Zones;

import java.util.List;

/**
 * What the {@link RoomCatalog} asks a {@link RoomSource} for: a level for {@code room}, with a door for each of its
 * exits and holding what the route says it holds. The route is the one authority on both: a source answers only with a
 * level that fits them, never the other way round.
 *
 * @param exits    the room's ways out, as {@link Route#exits} gives them
 * @param contents what the room holds, as {@link Route#contents} rolls it
 * @param zone     where in its zone the room's depth is, which decides what a spine room is made of
 * @param seed     the room's own seed ({@link RoomId#seed}), which every roll of its build follows from
 */
public record RoomRequest(RoomId room, List<Exit> exits, Contents contents, ZoneDepth zone, long seed) {
    public RoomRequest {
        exits = List.copyOf(exits);
    }

    /**
     * The request for {@code room} of {@code route} in the game of {@code gameSeed}.
     */
    public static RoomRequest of(RoomId room, Route route, long gameSeed) {
        return new RoomRequest(room, route.exits(room), route.contents(room),
            Zones.of(gameSeed, room.depth()), room.seed(gameSeed));
    }

    /**
     * What the room is.
     */
    public RoomKind kind() {
        return RoomKind.of(room, zone);
    }

    /**
     * What a chest of the room gives, unless its map names a table of its own.
     */
    LootTable chest() {
        return kind().chest(zone);
    }
}
