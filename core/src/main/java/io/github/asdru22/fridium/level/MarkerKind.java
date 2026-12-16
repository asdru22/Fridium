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
    ITEM("item", false),
    /**
     * Where a door stands, which leads the party to the map the marker {@linkplain Marker#to names}.
     */
    DOOR("door", false, true);

    /**
     * Name in saved maps.
     */
    public final String id;
    /**
     * Whether a marker of this kind names a {@link SpawnPool}.
     */
    public final boolean pooled;
    /**
     * Whether a marker of this kind names a map it leads to.
     */
    public final boolean leads;

    MarkerKind(String id, boolean pooled) {
        this(id, pooled, false);
    }

    MarkerKind(String id, boolean pooled, boolean leads) {
        this.id = id;
        this.pooled = pooled;
        this.leads = leads;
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
