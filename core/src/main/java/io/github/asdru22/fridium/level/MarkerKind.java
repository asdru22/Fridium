package io.github.asdru22.fridium.level;

/**
 * What a {@link Marker} on a level's tile stands for. The creative mode places them; the server reads them when the
 * level starts.
 */
public enum MarkerKind {
    /**
     * Where heroes appear, in join order; later ones reuse them.
     */
    HERO("hero", false),
    /**
     * Where a mob appears, picked from the marker's {@link SpawnPool}.
     */
    MOB("mob", true),
    /**
     * Where a chest stands.
     */
    CHEST("chest", false),
    /**
     * Where an item lies; which item is up to the server.
     */
    ITEM("item", false);

    /**
     * Name in saved maps.
     */
    public final String id;
    /**
     * Whether a marker of this kind names a {@link SpawnPool}.
     */
    public final boolean pooled;

    MarkerKind(String id, boolean pooled) {
        this.id = id;
        this.pooled = pooled;
    }

    /**
     * The kind a saved map calls {@code id}.
     *
     * @throws IllegalArgumentException for an unknown id
     */
    public static MarkerKind byId(String id) {
        for (var kind : values()) if (kind.id.equals(id)) return kind;
        throw new IllegalArgumentException("Unknown marker " + id);
    }
}
