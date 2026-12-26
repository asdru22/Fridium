package io.github.asdru22.fridium.server.route;

import java.util.List;

/**
 * What a {@link Content} wants standing together: the room's builder puts the first piece anywhere it may stand and the
 * others on the nearest free tiles.
 */
public record Cluster(List<Piece> pieces) {
    public Cluster {
        pieces = List.copyOf(pieces);
        if (pieces.isEmpty()) throw new IllegalArgumentException("A cluster needs a piece");
    }

    public static Cluster of(Piece... pieces) {
        return new Cluster(List.of(pieces));
    }
}
