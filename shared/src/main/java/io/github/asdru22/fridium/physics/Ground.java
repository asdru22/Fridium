package io.github.asdru22.fridium.physics;

/**
 * What actors move over: a grid of tiles, each with blocks from h = 0 up and maybe air between them. All that physics
 * and path finding ask of a {@link io.github.asdru22.fridium.content.level.Level}, so they know nothing of what it is
 * built of.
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

    int width();

    int height();

    /**
     * Whether actors never enter tile (f, g), whatever its height; true outside the grid.
     */
    boolean solid(int f, int g);

    /**
     * Height of the top of tile (f, g), where an actor on it stands: {@link #FLOOR_H} outside the grid, 0 for a hole.
     */
    float top(int f, int g);

    /**
     * Height of the highest block top on tile (f, g) at or below height {@code h}: the floor something there at that
     * height stands on. NaN for none, as under a block floating over a hole; {@link #FLOOR_H} outside the grid.
     */
    float floor(int f, int g, float h);

    /**
     * Height of the bottom of the lowest block on tile (f, g) not wholly below height {@code h}: how high something
     * standing there at {@code h} may reach. At or under {@code h} when {@code h} is inside a block; infinite with
     * nothing above, and outside the grid.
     */
    float ceiling(int f, int g, float h);

    /**
     * Height walkers path along on tile (f, g): the top of its lowest run of blocks with room for an actor
     * {@code clearance} tall above it, else its top.
     */
    float walkTop(int f, int g, float clearance);
}
