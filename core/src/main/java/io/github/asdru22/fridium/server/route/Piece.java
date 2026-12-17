package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.level.MarkerKind;
import io.github.asdru22.fridium.level.SpawnPool;

/**
 * One marker a {@link Content} puts in a room, wherever the room's builder finds a free tile for it.
 *
 * @param pool the pool a mob marker names, which the builder adds to the level; null for a kind naming nothing
 * @param away whether it stands away from where heroes appear, as mobs do, so a fight never starts on top of them
 */
public record Piece(MarkerKind kind, SpawnPool pool, boolean away) {
    public Piece {
        if ((kind.ref == MarkerKind.Ref.POOL) != (pool != null))
            throw new IllegalArgumentException("A " + kind.id + " piece " + (pool == null ? "needs" : "takes no") + " pool");
        if (kind.ref != MarkerKind.Ref.POOL && kind.ref != MarkerKind.Ref.NONE)
            throw new IllegalArgumentException("A " + kind.id + " marker is not room content");
    }

    /**
     * A piece naming nothing, such as a chest, standing anywhere.
     */
    public Piece(MarkerKind kind) {
        this(kind, null, false);
    }

    /**
     * A mob from {@code pool}, away from where heroes appear.
     */
    public static Piece mob(SpawnPool pool) {
        return new Piece(MarkerKind.MOB, pool, true);
    }

    /**
     * What its marker names: the pool's name, or null.
     */
    public String ref() {
        return pool == null ? null : pool.name();
    }
}
