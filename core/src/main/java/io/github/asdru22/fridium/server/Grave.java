package io.github.asdru22.fridium.server;

/**
 * Where a hero died outside the lobby: the map's id and the tile-space point its body fell. A player with a grave is
 * dead and gets no body until a revive, such as a tombstone, spawns one there from its {@link HeroSheet}.
 */
public record Grave(String map, float f, float g, float h) {
}
