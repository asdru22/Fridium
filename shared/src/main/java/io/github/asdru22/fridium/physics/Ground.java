package io.github.asdru22.fridium.physics;

/**
 * What actors move over: a grid of tiles, each with blocks from h = 0 up and maybe air between them. All that physics
 * and path finding ask of a {@link io.github.asdru22.fridium.content.level.Level}, so they know nothing of what it is
 * built of.
 * <p>
 * A block may be narrower than its tile, so what is on a tile depends on where on it one is: {@link #floor} and
 * {@link #ceiling} are asked with a footprint, a circle {@code radius} tiles around ({@code f}, {@code g}), 0 for a point
 * such as a projectile. They answer for one tile it touches.
 */
public interface Ground {
    /**
     * Height an actor stands at on plain floor: the floor blocks are at h = 0, so their top is at h = 1.
     */
    float FLOOR_H = 1;

    /**
     * The tile a world coordinate is on: tile (f, g) covers positions within half a tile of it.
     */
    static int tile(float coordinate) {
        return Math.round(coordinate);
    }

    /**
     * Whether a circle of {@code radius} tiles, or a point for 0, reaches into the square {@code half} tiles to each side
     * of a middle that the circle's own is ({@code df}, {@code dg}) tiles off. Touching its edge is not enough.
     */
    static boolean reaches(float df, float dg, float radius, float half) {
        float f = Math.abs(df) - half, g = Math.abs(dg) - half;
        if (f >= radius || g >= radius) return false;
        // Beside an edge that was all; past both, the corner is what is nearest.
        return f <= 0 || g <= 0 || f * f + g * g < radius * radius;
    }

    int width();

    int height();

    /**
     * Whether nobody ever stands on tile (f, g), at any height: over a hole, under a barrier, outside the grid.
     */
    boolean closed(int f, int g);

    /**
     * Height of the ground on tile (f, g), which is what one aims at: the top of its highest block, but of no barrier
     * and no tree. {@link #FLOOR_H} outside the grid, 0 for a hole.
     */
    float top(int f, int g);

    /**
     * Height of the highest block top on tile ({@code tf}, {@code tg}), under the footprint and at or below height
     * {@code h}: the floor something there at that height stands on. NaN for none, as in the side of a wall, over a
     * hole or outside the grid.
     */
    float floor(int tf, int tg, float f, float g, float radius, float h);

    /**
     * Height of the bottom of the lowest block on tile ({@code tf}, {@code tg}), over the footprint and not wholly below
     * height {@code h}: how high something standing there at {@code h} may reach. At or under {@code h} when {@code h}
     * is inside a block, and outside the grid; infinite with nothing above.
     */
    float ceiling(int tf, int tg, float f, float g, float radius, float h);

    /**
     * Top of the blocks that the very point (f, g) at height {@code h} is inside of, in a trunk only where the trunk is:
     * what stops an arrow there, and a blow ({@link Sight}). Infinite under a barrier; NaN in open air. Below the bottom of
     * the map counts as inside, its top 0, and outside the grid as inside a block {@link #FLOOR_H} tall.
     */
    float blockTopAt(float f, float g, float h);

    /**
     * Height of the floor that what falls from the sky onto the point (f, g) at height {@code h} lies on: the one below
     * it, as under a bridge or at the foot of a wall; the top of the block it is inside of; {@link #FLOOR_H} over a hole
     * and outside the grid. Whatever is narrower than its tile, such as a trunk, is left out. A point that is as high as
     * its own landing lies on a floor.
     */
    float landing(float f, float g, float h);

    /**
     * {@link #floor} of the one tile under the point (f, g).
     */
    default float floorAt(float f, float g, float h) {
        return floor(tile(f), tile(g), f, g, 0, h);
    }
}
