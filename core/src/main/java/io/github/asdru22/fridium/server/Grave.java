package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.server.route.RoomId;

/**
 * Where a hero died outside the lobby: its room (null on a level that is no room of the run, such as a playtested map)
 * and the tile-space point its body fell. A player with a grave is dead and gets no body until a revive, such as a
 * tombstone, spawns one there from its {@link HeroSheet}.
 */
public record Grave(RoomId room, float f, float g, float h) {
}
