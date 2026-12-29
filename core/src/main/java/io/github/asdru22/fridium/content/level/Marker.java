package io.github.asdru22.fridium.content.level;

/**
 * A mark on tile (f, g) of a level: where something appears when the level starts.
 *
 * @param ref what the marker names, as its kind's {@link MarkerKind#ref} says: a pool name for a mob, an exit name for a
 *            door, a loot table for a chest, an item for an item; null for kinds that name nothing. Null for a
 *            kind with a {@link MarkerKind#fallback} means that
 * @param turn quarter turns, 0 to 3, from the way the thing first looks, for kinds that {@link MarkerKind#turns};
 *             always 0 for the others
 */
public record Marker(MarkerKind kind, int f, int g, String ref, int turn) {
    public Marker {
        if (ref == null) ref = kind.fallback;
        boolean names = kind.ref != MarkerKind.Ref.NONE;
        if (names != (ref != null && !ref.isBlank()))
            throw new IllegalArgumentException(names ? "A " + kind.id + " marker needs a " + kind.ref.key
                : "A " + kind.id + " marker names nothing");
        if (names) kind.ref.check(ref);
        turn = kind.turns ? Math.floorMod(turn, 4) : 0;
    }

    /**
     * An unturned marker.
     */
    public Marker(MarkerKind kind, int f, int g, String ref) {
        this(kind, f, g, ref, 0);
    }

    /**
     * A marker naming nothing, as a hero marker, or one naming its kind's fallback.
     */
    public Marker(MarkerKind kind, int f, int g) {
        this(kind, f, g, null);
    }

    /**
     * This marker moved {@code df}, {@code dg} tiles, keeping everything else.
     */
    public Marker moved(int df, int dg) {
        return new Marker(kind, f + df, g + dg, ref, turn);
    }

    /**
     * This marker naming {@code ref}, keeping everything else.
     */
    public Marker naming(String ref) {
        return new Marker(kind, f, g, ref, turn);
    }

    /**
     * Whether this marker names {@code ref} as a {@code what}.
     */
    public boolean names(MarkerKind.Ref what, String ref) {
        return kind.ref == what && ref.equals(this.ref);
    }
}
