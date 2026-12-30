package io.github.asdru22.fridium.content.level;

import io.github.asdru22.fridium.components.physics.FacingComponent.Direction;

/**
 * A mark on tile (f, g) of a level: where something that is no prop appears when the level starts.
 *
 * @param ref what the marker names, as its kind's {@link MarkerKind#ref} says: a pool name for a mob, an item for an
 *            item; null for kinds that name nothing. Null for a kind with a {@link MarkerKind#fallback} means that
 */
public record Marker(MarkerKind kind, int f, int g, String ref) implements Placed {
    public Marker {
        ref = kind.ref.checked(ref, kind.fallback, kind.id + " marker");
    }

    /**
     * A marker naming nothing, as a hero marker, or one naming its kind's fallback.
     */
    public Marker(MarkerKind kind, int f, int g) {
        this(kind, f, g, null);
    }

    @Override
    public String id() {
        return kind.id;
    }

    @Override
    public Ref what() {
        return kind.ref;
    }

    @Override
    public Direction facing() {
        return null;
    }

    @Override
    public Marker moved(int df, int dg) {
        return new Marker(kind, f + df, g + dg, ref);
    }

    /**
     * This marker naming {@code ref}, keeping everything else.
     */
    public Marker naming(String ref) {
        return new Marker(kind, f, g, ref);
    }
}
