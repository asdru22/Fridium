package io.github.asdru22.fridium.content.terrain;

import io.github.asdru22.fridium.content.level.SpawnPool;


/**
 * The mobs that hold a castle, in one camp per room. A room with no place far enough from the camps around it has none.
 *
 * @param mobs    the pool they are picked from
 * @param spacing tiles between the middles of two camps, and from where heroes appear, at least; keep it above the
 *                mobs' chase range by a few tiles, so camps are fought one at a time
 * @param hall    mobs in a hall on the way
 * @param side    mobs in a side room
 * @param end     mobs in the last room, before the door out
 */
public record Garrison(SpawnPool mobs, int spacing, Span hall, Span side, Span end) {
    /**
     * Most mobs in a camp: it is 3 by 3 tiles, and may have a chest on one of them.
     */
    private static final int MOST = 8;

    public Garrison {
        if (mobs == null) throw new IllegalArgumentException("a garrison needs mobs");
        if (spacing < 3) throw new IllegalArgumentException("camps " + spacing + " tiles apart");
        if (Math.max(hall.max(), Math.max(side.max(), end.max())) > MOST)
            throw new IllegalArgumentException("camps of over " + MOST + " mobs");
    }
}
