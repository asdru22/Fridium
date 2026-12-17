package io.github.asdru22.fridium.server.route;

import java.util.List;
import java.util.SplittableRandom;

/**
 * One kind of thing a room may hold, such as a fight or loot: it says which markers it puts in the room's map, and the
 * room's builder finds them a place. A new kind of content is a new implementation and a constant here, plus its odds
 * in {@link ContentOdds}; no builder changes.
 */
public interface Content {
    /**
     * Mobs from the depth's pools.
     */
    Content FIGHT = new Fight();
    /**
     * A chest.
     */
    Content LOOT = new Loot();

    /**
     * Name in logs and, later, in a branch door's label.
     */
    String id();

    /**
     * What this content puts in {@code room}, rolled from {@code rng}, which follows from the room's seed.
     */
    List<Piece> pieces(RoomId room, SplittableRandom rng);
}
