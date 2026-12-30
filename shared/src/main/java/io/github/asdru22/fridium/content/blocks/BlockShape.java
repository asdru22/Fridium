package io.github.asdru22.fridium.content.blocks;

/**
 * What of a block's place in its stack nobody can be in, neither actors nor projectiles: a box around the middle of the
 * tile, or nothing at all.
 *
 * @param half   tiles from the middle of the tile to each side of the box: 0.5 for one as wide as the tile
 * @param bottom where the box starts, in blocks over the bottom of the block's place
 * @param top    where it ends, in blocks over the bottom of the block's place; infinite for one without end
 */
public record BlockShape(float half, float bottom, float top) {
    /**
     * The whole place.
     */
    public static final BlockShape FULL = new BlockShape(0.5f, 0, 1);
    /**
     * The lower half, a step walked up without a jump.
     */
    public static final BlockShape HALF = new BlockShape(0.5f, 0, 0.5f);
    /**
     * Nothing: everyone passes.
     */
    public static final BlockShape NONE = new BlockShape(0, 0, 0);
    /**
     * A post a quarter of a tile wide in the middle: an actor fits between two of them on tiles side by side.
     */
    public static final BlockShape TRUNK = new BlockShape(0.125f, 0, 1);
    /**
     * Half a tile wide in the middle and nearly as high as a block: about the size of an actor.
     */
    public static final BlockShape JAR = new BlockShape(0.25f, 0, 0.875f);
    /**
     * As wide as the tile and hardly lower than a block, so it still takes a jump.
     */
    public static final BlockShape BOULDER = new BlockShape(0.5f, 0, 0.75f);
    /**
     * All from where it sits upward, without end.
     */
    public static final BlockShape BARRIER = new BlockShape(0.5f, 0, Float.POSITIVE_INFINITY);

    public BlockShape {
        if (half < 0 || half > 0.5f) throw new IllegalArgumentException("A shape stays on its tile, got " + half);
        if (bottom < 0 || top < bottom) throw new IllegalArgumentException("No box from " + bottom + " to " + top);
    }

    /**
     * Whether nothing is in the way.
     */
    public boolean empty() {
        return half == 0 || top == bottom;
    }

    /**
     * Whether it takes up its whole tile, so whoever is on the tile is over, in or under it.
     */
    public boolean wide() {
        return half == 0.5f;
    }

    /**
     * Whether it goes up without end, so nobody is ever on top of it.
     */
    public boolean endless() {
        return top == Float.POSITIVE_INFINITY;
    }
}
