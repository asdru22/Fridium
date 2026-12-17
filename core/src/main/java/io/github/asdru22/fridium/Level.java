package io.github.asdru22.fridium;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.content.blocks.BlockDef;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.decos.DecoDef;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.level.LevelFormat;
import io.github.asdru22.fridium.level.Marker;
import io.github.asdru22.fridium.level.MarkerKind;
import io.github.asdru22.fridium.level.SpawnPool;
import io.github.asdru22.fridium.physics.Collision;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The play area: a grid of tiles, each a stack of {@link BlockDef blocks} from h = 0 up, so a plain floor tile is one
 * block whose top is at {@link #FLOOR_H}; every extra block raises the top by its height. A tile with a solid block,
 * such as a wall, is solid: actors never enter it, whatever its height. So is a tile with no block at all, a hole in
 * the map. A stack may hold {@link BlockDef#air air} under its top, so blocks above float, and actors walk under
 * them where the gap is tall enough: see {@link #floor} and {@link #ceiling}. A tile may also carry one {@link DecoDef decoration} on its top, which only clients draw: it never
 * collides or blocks. Tile (f, g) covers world positions within half a tile of (f, g). Everything outside the grid counts as
 * solid. How actors move through it is up to {@link Collision}. {@link Marker Markers} say where things appear when it
 * starts, mobs from the level's {@link SpawnPool spawn pools}. A hand-made map may name the {@link #depth} of the run
 * whose spine room it is, instead of a generated one. The host sends it to every client as
 * {@link LevelFormat JSON}, which is also how maps are saved.
 */
public final class Level {
    /**
     * Height an actor stands at on plain floor: the floor blocks are at h = 0, so their top is at h = 1.
     */
    public static final float FLOOR_H = 1;
    /**
     * Blocks a wall rises above the floor in {@link #parse}.
     */
    public static final int WALL_BLOCKS = 1;
    /**
     * What {@link #parse} makes its {@code D} door markers name: no exit, so in a room each takes the next one.
     */
    public static final String PARSED_DOOR = "next";

    /**
     * Name of the pool {@link #parse} gives its {@code O} markers.
     */
    public static final String PARSED_POOL = "orcs";

    private final int width;
    private final int height;
    /**
     * Depth of the run whose spine room this map is, from 1; 0 for none, such as the lobby or a generated room.
     */
    private final int depth;
    /**
     * Each tile's blocks, bottom first, by {@link #index}.
     */
    private final List<List<BlockDef>> columns;
    private final float[] tops;
    /**
     * Per tile, its runs of blocks with no air between, bottom first: where each starts and ends, in height.
     */
    private final float[][] bottoms, runTops;
    private final boolean[] solid;
    /**
     * Per tile: whether projectiles stop at its edge at any height, see {@link BlockDef#sealed}.
     */
    private final boolean[] sealed;
    /**
     * Each tile's decoration by {@link #index}, null for none.
     */
    private final DecoDef[] decos;
    private final List<Marker> markers;
    private final Map<MarkerKind, List<Marker>> byKind = new EnumMap<>(MarkerKind.class);
    private final Map<String, SpawnPool> pools;
    private final Array<Vector2> heroSpawns = new Array<>();
    /**
     * Every door's tile, in marker order.
     */
    private final Array<Vector2> doors = new Array<>();
    /**
     * The first tile one can stand on, only for a level with no hero spawn and no door; else empty.
     */
    private Array<Vector2> standable = new Array<>();
    private final float maxBlocks;

    private Level(Builder b) {
        width = b.width;
        height = b.height;
        depth = b.depth;
        columns = new ArrayList<>(b.columns.size());
        tops = new float[width * height];
        solid = new boolean[width * height];
        sealed = new boolean[width * height];
        bottoms = new float[width * height][];
        runTops = new float[width * height][];
        decos = b.decos.clone();
        float highest = 0;
        for (int i = 0; i < b.columns.size(); i++) {
            var stack = List.copyOf(b.columns.get(i));
            columns.add(stack);
            float top = 0;
            boolean wall = stack.isEmpty();
            var runs = new ArrayList<float[]>();
            for (var block : stack) {
                if (!block.air()) {
                    if (runs.isEmpty() || runs.getLast()[1] != top) runs.add(new float[]{top, top});
                    runs.getLast()[1] = top + block.height();
                }
                top += block.height();
                wall |= block.solid();
                sealed[i] |= block.sealed();
            }
            bottoms[i] = new float[runs.size()];
            runTops[i] = new float[runs.size()];
            for (int r = 0; r < runs.size(); r++) {
                bottoms[i][r] = runs.get(r)[0];
                runTops[i][r] = runs.get(r)[1];
            }
            if (decos[i] != null && stack.isEmpty())
                throw new IllegalArgumentException("Deco " + decos[i].id() + " over a hole at " + i % width + ", " + i / width);
            tops[i] = top;
            solid[i] = wall;
            highest = Math.max(highest, top - FLOOR_H);
        }
        maxBlocks = highest;
        pools = Collections.unmodifiableMap(new LinkedHashMap<>(b.pools));
        markers = List.copyOf(b.markers);
        for (var kind : MarkerKind.values()) byKind.put(kind, new ArrayList<>());
        for (var marker : markers) {
            if (!inside(marker.f(), marker.g()))
                throw new IllegalArgumentException("Marker outside the level at " + marker.f() + ", " + marker.g());
            if (marker.kind().ref == MarkerKind.Ref.POOL && !pools.containsKey(marker.ref()))
                throw new IllegalArgumentException("Marker names unknown spawn pool " + marker.ref());
            byKind.get(marker.kind()).add(marker);
        }
        byKind.replaceAll((kind, list) -> List.copyOf(list));
        for (var spawn : byKind.get(MarkerKind.HERO)) heroSpawns.add(new Vector2(spawn.f(), spawn.g()));
        for (var door : byKind.get(MarkerKind.DOOR)) doors.add(new Vector2(door.f(), door.g()));
        // A level with neither hero spawns nor doors still has somewhere to stand.
        if (heroSpawns.isEmpty() && doors.isEmpty()) standable = firstFloor();
    }

    public static Builder builder(int width, int height) {
        return new Builder(width, height);
    }

    /**
     * A walled 16x16 grass room with a hill in the middle, climbed by half steps, and a full block near the spawn
     * that takes a jump: a bit of everything, to try heroes and content in.
     */
    public static Level testRoom() {
        return parse(
            "##################",
            "#...O....OOOOOO..#",
            "#................#",
            "#.OOOO..O........#",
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
     * alphabet ({@code a} = 0.5, {@code b} = 1.5, {@code c} = 2.5, ...), {@code P} floor where a hero appears,
     * {@code O} floor where an orc appears (from the pool {@link #PARSED_POOL}), {@code I} floor where an item lies,
     * {@code C} floor with a chest and {@code D} floor with a door naming {@link #PARSED_DOOR}. Raised tiles are dirt under
     * grass, or under a half block of grass.
     */
    public static Level parse(String... rows) {
        int width = rows[0].length();
        var b = builder(width, rows.length);
        b.pool(new SpawnPool(PARSED_POOL, List.of(new SpawnPool.Entry(Enemies.ORC, 1))));
        for (int r = 0; r < rows.length; r++) {
            if (rows[r].length() != width)
                throw new IllegalArgumentException("Level row " + r + " is not " + width + " wide");
            int g = rows.length - 1 - r;
            for (int f = 0; f < width; f++) {
                char c = rows[r].charAt(f);
                var stack = new ArrayList<BlockDef>();
                switch (c) {
                    case '#' -> {
                        for (int h = 0; h <= WALL_BLOCKS; h++) stack.add(Blocks.WALL);
                    }
                    case '.' -> stack.add(Blocks.GRASS);
                    case 'P' -> mark(b, stack, new Marker(MarkerKind.HERO, f, g));
                    case 'O' -> mark(b, stack, new Marker(MarkerKind.MOB, f, g, PARSED_POOL));
                    case 'I' -> mark(b, stack, new Marker(MarkerKind.ITEM, f, g));
                    case 'C' -> mark(b, stack, new Marker(MarkerKind.CHEST, f, g));
                    case 'D' -> mark(b, stack, new Marker(MarkerKind.DOOR, f, g, PARSED_DOOR));
                    default -> {
                        if (c >= '0' && c <= '9') {
                            for (int h = 0; h < c - '0'; h++) stack.add(Blocks.DIRT);
                            stack.add(Blocks.GRASS);
                        } else if (c >= 'a' && c <= 'j') {
                            for (int h = 0; h <= c - 'a'; h++) stack.add(Blocks.DIRT);
                            stack.add(Blocks.HALF_GRASS);
                        } else {
                            throw new IllegalArgumentException("Unknown level tile '" + c + "'");
                        }
                    }
                }
                b.column(f, g, stack);
            }
        }
        return b.build();
    }

    private static void mark(Builder b, List<BlockDef> stack, Marker marker) {
        stack.add(Blocks.GRASS);
        b.mark(marker);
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
     * Depth of the run whose spine room this map is, from 1; 0 for none.
     */
    public int depth() {
        return depth;
    }

    /**
     * The blocks of tile (f, g), bottom first; empty outside the grid and for a hole.
     */
    public List<BlockDef> column(int f, int g) {
        return inside(f, g) ? columns.get(index(f, g)) : List.of();
    }

    /**
     * The decoration on top of tile (f, g), or null for none and outside the grid.
     */
    public DecoDef deco(int f, int g) {
        return inside(f, g) ? decos[index(f, g)] : null;
    }

    /**
     * Blocks above the floor block on tile (f, g), a multiple of 0.5; 0 outside the grid, -1 for a hole.
     */
    public float blocks(int f, int g) {
        return top(f, g) - FLOOR_H;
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
     * Height of the top of tile (f, g), where an actor on it stands: {@link #FLOOR_H} outside the grid, 0 for a hole.
     */
    public float top(int f, int g) {
        return inside(f, g) ? tops[index(f, g)] : FLOOR_H;
    }

    /**
     * Height of the highest block top on tile (f, g) at or below height {@code h}: the floor something there at that
     * height stands on. NaN for none, as under a block floating over a hole; {@link #FLOOR_H} outside the grid.
     */
    public float floor(int f, int g, float h) {
        if (!inside(f, g)) return FLOOR_H;
        int i = index(f, g);
        float floor = Float.NaN;
        for (int r = 0; r < runTops[i].length && runTops[i][r] <= h; r++) floor = runTops[i][r];
        return floor;
    }

    /**
     * Height of the bottom of the lowest block on tile (f, g) not wholly below height {@code h}: how high something
     * standing there at {@code h} may reach. At or under {@code h} when {@code h} is inside a block; infinite with
     * nothing above, and outside the grid.
     */
    public float ceiling(int f, int g, float h) {
        if (!inside(f, g)) return Float.POSITIVE_INFINITY;
        int i = index(f, g);
        for (int r = 0; r < runTops[i].length; r++) if (runTops[i][r] > h) return bottoms[i][r];
        return Float.POSITIVE_INFINITY;
    }

    /**
     * Top of the block on tile (f, g) that height {@code h} is inside of, or NaN when {@code h} is in open air there.
     * Below the bottom of the map counts as inside, its top 0, and outside the grid as inside a block {@link #FLOOR_H}
     * tall, as {@link #top} has it.
     */
    public float blockTop(int f, int g, float h) {
        if (!inside(f, g)) return h <= FLOOR_H ? FLOOR_H : Float.NaN;
        if (h <= 0) return 0;
        int i = index(f, g);
        for (int r = 0; r < runTops[i].length; r++) if (bottoms[i][r] < h && h <= runTops[i][r]) return runTops[i][r];
        return Float.NaN;
    }

    /**
     * {@link #blockTop} of the tile under the point (f, g).
     */
    public float blockTopAt(float f, float g, float h) {
        return blockTop(tile(f), tile(g), h);
    }

    /**
     * Height walkers path along on tile (f, g): the top of its lowest run of blocks with room for an actor
     * {@code clearance} tall above it, else its top.
     */
    public float walkTop(int f, int g, float clearance) {
        if (!inside(f, g)) return FLOOR_H;
        int i = index(f, g);
        for (int r = 0; r < runTops[i].length - 1; r++)
            if (bottoms[i][r + 1] - runTops[i][r] >= clearance) return runTops[i][r];
        return tops[i];
    }

    /**
     * The tiles of the hero spawn markers, in marker order; may be empty. Heroes appear at {@link #spawns}.
     */
    public Array<Vector2> heroSpawns() {
        return heroSpawns;
    }

    /**
     * Where heroes appear when they come in other than through a door (the game's start, a respawn, a player coming
     * back), in join order, later ones reusing them: the hero spawn markers, which a level may lack; then its doors;
     * for a level with neither, its lowest tile one can stand on. Never empty.
     */
    public Array<Vector2> spawns() {
        if (!heroSpawns.isEmpty()) return heroSpawns;
        return doors.isEmpty() ? standable : doors;
    }

    /**
     * Where heroes coming through a door appear when no door leads back where they came from, in join order: on any
     * door, so a door always decides; only a level with no door falls back to its {@link #spawns}. Never empty. The
     * server picks the doors leading back itself, as only it knows where each door leads.
     */
    public Array<Vector2> arrivals() {
        return doors.isEmpty() ? spawns() : doors;
    }

    /**
     * The lowest tile one can stand on, the first such in row order, so not on top of a wall.
     */
    private Array<Vector2> firstFloor() {
        int best = -1;
        for (int i = 0; i < solid.length; i++) if (!solid[i] && (best < 0 || tops[i] < tops[best])) best = i;
        if (best < 0) throw new IllegalArgumentException("Level has no tile to stand on");
        var found = new Array<Vector2>();
        found.add(new Vector2(best % width, best / width));
        return found;
    }

    /**
     * Every marker, in the order they were added.
     */
    public List<Marker> markers() {
        return markers;
    }

    public List<Marker> markers(MarkerKind kind) {
        return byKind.get(kind);
    }

    public Collection<SpawnPool> pools() {
        return pools.values();
    }

    /**
     * The pool a {@link MarkerKind#MOB} marker names; every one it names exists.
     */
    public SpawnPool pool(String name) {
        var pool = pools.get(name);
        if (pool == null) throw new IllegalArgumentException("Unknown spawn pool " + name);
        return pool;
    }

    /**
     * Height of the top of the single tile under the point (f, g), for things without a footprint like arrows.
     */
    public float topAt(float f, float g) {
        return top(tile(f), tile(g));
    }

    /**
     * Whether projectiles never enter the tile under the point (f, g), at any height; false outside the grid.
     */
    public boolean sealedAt(float f, float g) {
        int tf = tile(f), tg = tile(g);
        return inside(tf, tg) && sealed[index(tf, tg)];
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

    /**
     * Collects a level's tiles, markers and pools, then checks them in {@link #build}: every tile starts a hole.
     */
    public static final class Builder {
        private final int width;
        private final int height;
        private final List<List<BlockDef>> columns;
        private final DecoDef[] decos;
        private final List<Marker> markers = new ArrayList<>();
        private final Map<String, SpawnPool> pools = new LinkedHashMap<>();
        private int depth;

        private Builder(int width, int height) {
            if (width < 1 || height < 1) throw new IllegalArgumentException("Level must be at least 1x1");
            this.width = width;
            this.height = height;
            columns = new ArrayList<>(width * height);
            for (int i = 0; i < width * height; i++) columns.add(List.of());
            decos = new DecoDef[width * height];
        }

        /**
         * Sets the blocks of tile (f, g), bottom first. Only the top one may {@link BlockDef#capsStack cap} the stack,
         * and it may not be {@link BlockDef#air air}.
         */
        public Builder column(int f, int g, List<BlockDef> stack) {
            if (f < 0 || g < 0 || f >= width || g >= height)
                throw new IllegalArgumentException("Tile outside the level at " + f + ", " + g);
            if (!stack.isEmpty() && stack.getLast().air())
                throw new IllegalArgumentException("Stack topped by air at " + f + ", " + g);
            for (int i = 0; i < stack.size() - 1; i++) {
                if (stack.get(i).capsStack())
                    throw new IllegalArgumentException("Block " + stack.get(i).id() + " must top its stack at " + f + ", " + g);
            }
            columns.set(g * width + f, List.copyOf(stack));
            return this;
        }

        /**
         * Puts {@code deco}, or nothing for null, on top of tile (f, g), which must have blocks by {@link #build}.
         */
        public Builder deco(int f, int g, DecoDef deco) {
            if (f < 0 || g < 0 || f >= width || g >= height)
                throw new IllegalArgumentException("Deco outside the level at " + f + ", " + g);
            decos[g * width + f] = deco;
            return this;
        }

        /**
         * Makes the level the spine room of {@code depth}, from 1; 0 (the default) for none.
         */
        public Builder depth(int depth) {
            if (depth < 0) throw new IllegalArgumentException("depth " + depth + " below 0");
            this.depth = depth;
            return this;
        }

        public Builder mark(Marker marker) {
            markers.add(marker);
            return this;
        }

        public Builder pool(SpawnPool pool) {
            if (pools.put(pool.name(), pool) != null)
                throw new IllegalArgumentException("Duplicate spawn pool " + pool.name());
            return this;
        }

        /**
         * @throws IllegalArgumentException if a marker is outside the grid or names a pool the level lacks, a
         *                                  decoration is over a hole, or there is no hero spawn
         */
        public Level build() {
            return new Level(this);
        }
    }
}
