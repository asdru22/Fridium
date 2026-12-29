package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.content.route.RoomId;


/**
 * Where a hero died outside the lobby: its room (null on a level that is no room of the run, such as a playtested map)
 * and the tile-space point its body fell. A player with a grave is dead and gets no body until a revive spawns one
 * there from its {@link HeroSheet}: while the party is in that room, the grave stands there as a
 * {@link io.github.asdru22.fridium.entities.Tombstone}, which a living teammate holds to bring the hero back.
 */
public record Grave(RoomId room, float f, float g, float h) {
}
