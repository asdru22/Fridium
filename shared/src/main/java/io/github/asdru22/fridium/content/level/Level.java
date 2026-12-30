package io.github.asdru22.fridium.content.level;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.content.blocks.BlockDef;
import io.github.asdru22.fridium.content.blocks.BlockState;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.decos.DecoDef;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.physics.Collision;
import io.github.asdru22.fridium.physics.Ground;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The play area: a grid of tiles, each a stack of {@link BlockState blocks} from h = 0 up, so a plain floor tile is one
 * block whose top is at {@link #FLOOR_H}; every extra block raises the top by its height. What of a tile is in the way
 * depends on the {@link io.github.asdru22.fridium.content.blocks.BlockShape shapes} of its blocks: one walks past a
 * trunk, and gets over a barrier at no height. Nobody enters a tile with no block at all, a hole in the map. A stack may
 * hold {@link BlockDef#air air} under its top, so blocks above float, and actors walk under them where the gap is tall
 * enough: see {@link #floor} and {@link #ceiling}. A tile may also carry one {@link DecoDef decoration} on its top, which only clients draw: it never
 * collides or blocks. Tile (f, g) covers world positions within half a tile of (f, g). Nobody enters what is
 * outside the grid. How actors move through it is up to {@link Collision}. {@link Marker Markers} say where things appear when it
 * starts, mobs from the level's {@link SpawnPool spawn pools}. The host sends it to every client as
 * {@link LevelFormat JSON}, which is also how maps are saved. Its size, markers and pools never change; a tile may, while
 * it is played ({@link #change}).
 */
public final class Level implements Ground {
    /**
     * Blocks a wall rises above the floor in {@link #parse}.
     */
    public static final int WALL_BLOCKS = 1;
    /**
     * What {@link #parse} makes its {@code D} door markers name, and generated terrain its door: no exit, so in a
     * room each takes the next one.
     */
    public static final String PARSED_DOOR = "next";

    /**
     * Name of the pool {@link #parse} gives its {@code O} markers.
     */
    public static final String PARSED_POOL = "orcs";

    private final int width;
    private final int height;
    /**
     * Each tile's blocks, by {@link #index}.
     */
    private final TileStack[] columns;
    /**
     * Each tile's decoration by {@link #index}, null for none.
     */
    private final DecoDef[] decos;
    private final List<Marker> markers;
    private final Map<MarkerKind, List<Marker>> byKind;
    private final Map<String, SpawnPool> pools;
    private final Array<Vector2> heroSpawns;
    /**
     * Every door's tile, in marker order.
     */
    private final Array<Vector2> doors;
    /**
     * The first tile one can stand on, only for a level with no hero spawn and no door; else empty.
     */
    private Array<Vector2> standable = new Array<>();
    private float maxBlocks;

    private Level(Builder b) {
        width = b.width;
        height = b.height;
        columns = b.columns.clone();
        decos = b.decos.clone();
        for (int i = 0; i < columns.length; i++)
            if (decos[i] != null) checkDeco(columns[i], decos[i], i % width, i / width);
        maxBlocks = highest() - FLOOR_H;
        pools = Collections.unmodifiableMap(new LinkedHashMap<>(b.pools));
        markers = List.copyOf(b.markers);
        byKind = new EnumMap<>(MarkerKind.class);
        for (var kind : MarkerKind.values()) byKind.put(kind, new ArrayList<>());
        for (var marker : markers) {
            if (!inside(marker.f(), marker.g()))
                throw new IllegalArgumentException("Marker outside the level at " + marker.f() + ", " + marker.g());
            if (marker.kind().ref == MarkerKind.Ref.POOL && !pools.containsKey(marker.ref()))
                throw new IllegalArgumentException("Marker names unknown spawn pool " + marker.ref());
            byKind.get(marker.kind()).add(marker);
        }
        byKind.replaceAll((kind, list) -> List.copyOf(list));
        heroSpawns = new Array<>();
        for (var spawn : byKind.get(MarkerKind.HERO)) heroSpawns.add(new Vector2(spawn.f(), spawn.g()));
        doors = new Array<>();
        for (var door : byKind.get(MarkerKind.DOOR)) doors.add(new Vector2(door.f(), door.g()));
        // A level with neither hero spawns nor doors still has somewhere to stand.
        if (heroSpawns.isEmpty() && doors.isEmpty()) standable = firstFloor();
    }

    /**
     * See {@link #copy}.
     */
    private Level(Level other) {
        width = other.width;
        height = other.height;
        columns = other.columns.clone();
        decos = other.decos.clone();
        maxBlocks = other.maxBlocks;
        standable = other.standable;
        // What never changes is shared.
        pools = other.pools;
        markers = other.markers;
        byKind = other.byKind;
        heroSpawns = other.heroSpawns;
        doors = other.doors;
    }

    /**
     * This level as it is now, which a {@link #change} of either leaves alone in the other. A match plays on its own, so
     * the map, which the next match may start from, stays as it was read.
     */
    public Level copy() {
        return new Level(this);
    }

    /**
     * Makes one tile what {@code change} says. Whoever asks this level finds it so from then on; what was made of it
     * must be told, which is what the server's {@link io.github.asdru22.fridium.level.LevelChanger} and the client's
     * {@link io.github.asdru22.fridium.systems.net.LevelSync} do: change a level in play through them. Only on the
     * thread that plays the level.
     *
     * @throws IllegalArgumentException if the tile is outside the grid, its blocks do not stack ({@link TileStack}), its
     *                                  decoration is over a hole, or it leaves a level with no hero spawn and no door
     *                                  without a tile to stand on; the level is then as it was
     */
    public void change(TileChange change) {
        int f = change.f(), g = change.g();
        if (!inside(f, g)) throw new IllegalArgumentException("Tile outside the level at " + f + ", " + g);
        var column = column(f, g, change.blocks());
        if (change.deco() != null) checkDeco(column, change.deco(), f, g);
        int i = index(f, g);
        var was = columns[i];
        columns[i] = column;
        if (heroSpawns.isEmpty() && doors.isEmpty()) {
            try {
                standable = firstFloor();
            } catch (IllegalArgumentException e) {
                columns[i] = was;
                throw e;
            }
        }
        decos[i] = change.deco();
        maxBlocks = highest() - FLOOR_H;
    }

    /**
     * Whether {@code change} would make its tile other than it is.
     */
    public boolean differs(TileChange change) {
        return !column(change.f(), change.g()).equals(change.blocks()) || deco(change.f(), change.g()) != change.deco();
    }

    /**
     * Height of the highest tile, at least {@link #FLOOR_H}.
     */
    private float highest() {
        float highest = FLOOR_H;
        for (var column : columns) highest = Math.max(highest, column.top());
        return highest;
    }

    /**
     * {@code stack} as the column of tile (f, g).
     *
     * @throws IllegalArgumentException if it does not stack
     */
    private static TileStack column(int f, int g, List<BlockState> stack) {
        try {
            return new TileStack(stack);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(e.getMessage() + " at " + f + ", " + g, e);
        }
    }

    private static void checkDeco(TileStack column, DecoDef deco, int f, int g) {
        if (column.blocks().isEmpty())
            throw new IllegalArgumentException("Deco " + deco.id() + " over a hole at " + f + ", " + g);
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
                var stack = new ArrayList<BlockState>();
                switch (c) {
                    case '#' -> {
                        for (int h = 0; h <= WALL_BLOCKS; h++) stack.add(Blocks.WALL.state());
                    }
                    case '.' -> stack.add(Blocks.GRASS.state());
                    case 'P' -> mark(b, stack, new Marker(MarkerKind.HERO, f, g));
                    case 'O' -> mark(b, stack, new Marker(MarkerKind.MOB, f, g, PARSED_POOL));
                    case 'I' -> mark(b, stack, new Marker(MarkerKind.ITEM, f, g));
                    case 'C' -> mark(b, stack, new Marker(MarkerKind.CHEST, f, g));
                    case 'D' -> mark(b, stack, new Marker(MarkerKind.DOOR, f, g, PARSED_DOOR));
                    default -> {
                        if (c >= '0' && c <= '9') {
                            for (int h = 0; h < c - '0'; h++) stack.add(Blocks.DIRT.state());
                            stack.add(Blocks.GRASS.state());
                        } else if (c >= 'a' && c <= 'j') {
                            for (int h = 0; h <= c - 'a'; h++) stack.add(Blocks.DIRT.state());
                            stack.add(Blocks.HALF_GRASS.state());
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

    private static void mark(Builder b, List<BlockState> stack, Marker marker) {
        stack.add(Blocks.GRASS.state());
        b.mark(marker);
    }

    @Override
    public int width() {
        return width;
    }

    @Override
    public int height() {
        return height;
    }

    /**
     * The blocks of tile (f, g), bottom first; empty outside the grid and for a hole.
     */
    public List<BlockState> column(int f, int g) {
        return inside(f, g) ? columns[index(f, g)].blocks() : List.of();
    }

    /**
     * The highest block of tile (f, g) that players see, or null where the map ends for them: outside the grid, over a
     * hole, and where every block is {@link BlockDef#hidden hidden}, like the invisible wall around open land.
     */
    public BlockState highestDrawn(int f, int g) {
        for (var block : column(f, g).reversed()) if (!block.block().hidden()) return block;
        return null;
    }

    /**
     * The decoration on top of tile (f, g), or null for none and outside the grid.
     */
    public DecoDef deco(int f, int g) {
        return inside(f, g) ? decos[index(f, g)] : null;
    }

    /**
     * Blocks the ground on tile (f, g) is above the floor block, see {@link #top}; 0 outside the grid, -1 for a hole.
     */
    public float blocks(int f, int g) {
        return top(f, g) - FLOOR_H;
    }

    /**
     * The most blocks the ground of any tile is above the floor block, walls included.
     */
    public float maxBlocks() {
        return maxBlocks;
    }

    @Override
    public boolean closed(int f, int g) {
        return !inside(f, g) || columns[index(f, g)].closed();
    }

    @Override
    public float top(int f, int g) {
        return inside(f, g) ? columns[index(f, g)].top() : FLOOR_H;
    }

    @Override
    public float floor(int tf, int tg, float f, float g, float half, float h) {
        return inside(tf, tg) ? columns[index(tf, tg)].floor(f - tf, g - tg, half, h) : Float.NaN;
    }

    @Override
    public float ceiling(int tf, int tg, float f, float g, float half, float h) {
        return inside(tf, tg) ? columns[index(tf, tg)].ceiling(f - tf, g - tg, half, h) : Float.NEGATIVE_INFINITY;
    }

    /**
     * Height of the floor on tile (f, g) at or below height {@code h}, as it is beside whatever is narrower than the
     * tile, such as a trunk: for what lies on the whole tile. NaN for none and outside the grid.
     */
    public float floor(int f, int g, float h) {
        return inside(f, g) ? columns[index(f, g)].floor(h) : Float.NaN;
    }

    /**
     * Top of the blocks on tile (f, g), those narrower than it left out, that height {@code h} is inside of, infinite
     * under a barrier; NaN when {@code h} is in open air there. Below the bottom of the map counts as inside, its top
     * 0, and outside the grid as inside a block {@link #FLOOR_H} tall, as {@link #top} has it.
     */
    public float blockTop(int f, int g, float h) {
        if (!inside(f, g)) return h <= FLOOR_H ? FLOOR_H : Float.NaN;
        return h <= 0 ? 0 : columns[index(f, g)].blockTop(h);
    }

    /**
     * {@link #blockTop} at the very point (f, g): in a trunk only where the trunk is.
     */
    public float blockTopAt(float f, float g, float h) {
        int tf = Ground.tile(f), tg = Ground.tile(g);
        if (!inside(tf, tg)) return h <= FLOOR_H ? FLOOR_H : Float.NaN;
        return h <= 0 ? 0 : columns[index(tf, tg)].blockTop(f - tf, g - tg, h);
    }

    /**
     * Top of the blocks one aims at that the point (f, g) at height {@code h} is inside of, 0 below the bottom of the
     * map; NaN where aiming looks past what is there: over open air, a {@link #closed} tile, and a tree.
     */
    public float aimedTopAt(float f, float g, float h) {
        int tf = Ground.tile(f), tg = Ground.tile(g);
        if (closed(tf, tg)) return Float.NaN;
        return h <= 0 ? 0 : columns[index(tf, tg)].aimedTop(h);
    }

    /**
     * Whether a barrier is at the point (f, g) at height {@code h}; false outside the grid, over which projectiles fly.
     */
    public boolean barredAt(float f, float g, float h) {
        int tf = Ground.tile(f), tg = Ground.tile(g);
        return inside(tf, tg) && columns[index(tf, tg)].endless(h);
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
        float lowest = Float.POSITIVE_INFINITY;
        for (int i = 0; i < columns.length; i++) {
            float h = Collision.stand(this, i % width, i / width);
            if (!(h < lowest)) continue;
            best = i;
            lowest = h;
        }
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
     * {@link #top} of the single tile under the point (f, g), for things without a footprint like arrows.
     */
    public float topAt(float f, float g) {
        return top(Ground.tile(f), Ground.tile(g));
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
        private final TileStack[] columns;
        private final DecoDef[] decos;
        private final List<Marker> markers = new ArrayList<>();
        private final Map<String, SpawnPool> pools = new LinkedHashMap<>();

        private Builder(int width, int height) {
            if (width < 1 || height < 1) throw new IllegalArgumentException("Level must be at least 1x1");
            this.width = width;
            this.height = height;
            columns = new TileStack[width * height];
            Arrays.fill(columns, TileStack.HOLE);
            decos = new DecoDef[width * height];
        }

        /**
         * Sets the blocks of tile (f, g), bottom first. Only the top one may {@link BlockDef#capsStack cap} the stack,
         * and it may not be {@link BlockDef#air air}.
         */
        public Builder column(int f, int g, List<BlockState> stack) {
            if (f < 0 || g < 0 || f >= width || g >= height)
                throw new IllegalArgumentException("Tile outside the level at " + f + ", " + g);
            columns[g * width + f] = Level.column(f, g, stack);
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
