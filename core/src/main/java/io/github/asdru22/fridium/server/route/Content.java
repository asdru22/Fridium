package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.Level;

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
     * Every kind, to be found by {@link #named}.
     */
    List<Content> ALL = List.of(FIGHT, LOOT);

    /**
     * The kind called {@code id}.
     *
     * @throws IllegalArgumentException if there is none
     */
    static Content named(String id) {
        return ALL.stream().filter(content -> content.id().equals(id)).findFirst()
            .orElseThrow(() -> new IllegalArgumentException("No content " + id));
    }

    /**
     * Name in logs.
     */
    String id();

    /**
     * What this content puts in {@code room}, rolled from {@code rng}, which follows from the room's seed.
     */
    List<Piece> pieces(RoomId room, SplittableRandom rng);

    /**
     * Whether {@code level} holds this content, built or hand-made: it has the markers this content would put there.
     */
    boolean in(Level level);
}
