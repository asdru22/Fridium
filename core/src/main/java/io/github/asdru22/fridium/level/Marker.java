package io.github.asdru22.fridium.level;

/**
 * A mark on tile (f, g) of a level: where something appears when the level starts.
 *
 * @param pool name of the level's {@link SpawnPool} a {@link MarkerKind#MOB} marker picks from; null for other kinds
 */
public record Marker(MarkerKind kind, int f, int g, String pool) {
    public Marker {
        if (kind.pooled != (pool != null))
            throw new IllegalArgumentException(kind.pooled ? "A " + kind.id + " marker needs a pool" : "Only pooled markers name a pool");
    }
}
