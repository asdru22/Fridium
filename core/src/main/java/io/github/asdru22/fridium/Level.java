package io.github.asdru22.fridium;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.physics.Collision;

/**
 * The play area both the server and its clients build from the same text, so they agree without sending it: a grid of
 * tiles, each a stack of blocks. A plain floor tile is one block, at h = 0, so its top is at {@link #FLOOR_H}; every
 * extra block raises the top by 1, a half block by 0.5. Walls are solid: actors never enter them, whatever their height. Tile (f, g) covers
 * world positions within half a tile of (f, g). Everything outside the grid counts as wall. How actors move through it
 * is up to {@link Collision}.
 */
public final class Level {
    /**
     * Height an actor stands at on plain floor: the floor blocks are at h = 0, so their top is at h = 1.
     */
    public static final float FLOOR_H = 1;
    /**
     * Blocks a wall rises above the floor. Walls block actors at any height; this is for drawing and arrows.
     */
    public static final int WALL_BLOCKS = 1;

    private final int width;
    private final int height;
    /**
     * Blocks above the floor block, per tile; a multiple of 0.5.
     */
    private final float[] blocks;
    private final boolean[] solid;
    private final Array<Vector2> heroSpawns = new Array<>();
    private final Array<Vector2> orcSpawns = new Array<>();
    private final Array<Vector2> itemSpawns = new Array<>();
    private final Array<Vector2> chestSpawns = new Array<>();
    private float maxBlocks;

    private Level(int width, int height) {
        this.width = width;
        this.height = height;
        blocks = new float[width * height];
        solid = new boolean[width * height];
    }

    /**
     * A walled 16x16 grass room with a hill in the middle, climbed by half steps, and a full block near the spawn
     * that takes a jump.
     */
    public static Level tutorial() {
        return parse(
            "##################",
            "#...O............#",
            "#................#",
            "#.......O........#",
            "#............O...#",
            "#...O............#",
            "#.....aaaaaa.....#",
            "#.....a1111a.....#",
            "#.....a1bb1a...O.#",
            "#.....a1bb1a.....#",
            "#.....a1111a.....#",
            "#.....aaaaaa.....#",
            "#................#",
            "#..P.........11..#",
            "#.PPP........11..#",
            "#..P.I...........#",
            "#.........C......#",
            "##################");
    }

    /**
     * Builds a level from rows of text. Each character is a tile along f; the first row has the highest g, so the
     * text reads like the map seen from above with g pointing up. {@code #} is a wall, {@code .} floor, a digit floor
     * raised by that many blocks, a letter floor raised by half a block more than the digit at its place in the
     * alphabet ({@code a} = 0.5, {@code b} = 1.5, {@code c} = 2.5, ...), {@code P} floor where a hero appears and {@code O} floor where an orc appears and {@code I} floor where an item lies and {@code C} floor with a chest.
     */
    public static Level parse(String... rows) {
        int width = rows[0].length();
        var level = new Level(width, rows.length);
        for (int r = 0; r < rows.length; r++) {
            if (rows[r].length() != width)
                throw new IllegalArgumentException("Level row " + r + " is not " + width + " wide");
            int g = rows.length - 1 - r;
            for (int f = 0; f < width; f++) {
                char c = rows[r].charAt(f);
                int i = level.index(f, g);
                switch (c) {
                    case '#' -> {
                        level.solid[i] = true;
                        level.blocks[i] = WALL_BLOCKS;
                    }
                    case '.' -> {
                    }
                    case 'P' -> level.heroSpawns.add(new Vector2(f, g));
                    case 'O' -> level.orcSpawns.add(new Vector2(f, g));
                    case 'I' -> level.itemSpawns.add(new Vector2(f, g));
                    case 'C' -> level.chestSpawns.add(new Vector2(f, g));
                    default -> {
                        if (c >= '0' && c <= '9') level.blocks[i] = c - '0';
                        else if (c >= 'a' && c <= 'j') level.blocks[i] = c - 'a' + 0.5f;
                        else throw new IllegalArgumentException("Unknown level tile '" + c + "'");
                    }
                }
                level.maxBlocks = Math.max(level.maxBlocks, level.blocks[i]);
            }
        }
        if (level.heroSpawns.isEmpty()) throw new IllegalArgumentException("Level has no hero spawn");
        return level;
    }

    /**
     * The tile a world coordinate is on: tile (f, g) covers positions within half a tile of it.
     */
    public static int tile(float coordinate) {
        return Math.round(coordinate);
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    /**
     * Blocks above the floor block on tile (f, g), a multiple of 0.5; 0 outside the grid.
     */
    public float blocks(int f, int g) {
        return inside(f, g) ? blocks[index(f, g)] : 0;
    }

    /**
     * The most blocks any tile has above the floor block, walls included.
     */
    public float maxBlocks() {
        return maxBlocks;
    }

    public boolean solid(int f, int g) {
        return !inside(f, g) || solid[index(f, g)];
    }

    /**
     * Height of the top of tile (f, g), where an actor on it stands.
     */
    public float top(int f, int g) {
        return FLOOR_H + blocks(f, g);
    }

    /**
     * Where heroes appear, in join order; later ones reuse them.
     */
    public Array<Vector2> heroSpawns() {
        return heroSpawns;
    }

    public Array<Vector2> orcSpawns() {
        return orcSpawns;
    }

    /**
     * Where an item lies when the level starts; which item is up to the server.
     */
    public Array<Vector2> itemSpawns() {
        return itemSpawns;
    }

    /**
     * Where a chest stands when the level starts.
     */
    public Array<Vector2> chestSpawns() {
        return chestSpawns;
    }

    /**
     * Height of the top of the single tile under the point (f, g), for things without a footprint like arrows.
     */
    public float topAt(float f, float g) {
        return top(tile(f), tile(g));
    }

    public boolean solidAt(float f, float g) {
        return solid(tile(f), tile(g));
    }

    public boolean inside(int f, int g) {
        return f >= 0 && g >= 0 && f < width && g < height;
    }

    private int index(int f, int g) {
        return g * width + f;
    }
}
