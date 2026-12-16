package io.github.asdru22.fridium.level;

/**
 * A mark on tile (f, g) of a level: where something appears when the level starts.
 *
 * @param pool name of the level's {@link SpawnPool} a {@link MarkerKind#MOB} marker picks from; null for other kinds
 * @param to   id of the map a {@link MarkerKind#DOOR} marker leads to; null for other kinds
 */
public record Marker(MarkerKind kind, int f, int g, String pool, String to) {
    public Marker {
        if (kind.pooled != (pool != null))
            throw new IllegalArgumentException(kind.pooled ? "A " + kind.id + " marker needs a pool" : "Only pooled markers name a pool");
        if (kind.leads != (to != null && !to.isBlank()))
            throw new IllegalArgumentException(kind.leads ? "A " + kind.id + " marker needs a map to lead to" : "Only doors lead to a map");
    }

    /**
     * A marker leading nowhere, as every kind but {@link MarkerKind#DOOR} is.
     */
    public Marker(MarkerKind kind, int f, int g, String pool) {
        this(kind, f, g, pool, null);
    }
}
