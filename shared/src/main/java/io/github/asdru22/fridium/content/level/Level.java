package io.github.asdru22.fridium.content.level;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.content.blocks.BlockDef;
import io.github.asdru22.fridium.content.blocks.BlockState;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.props.PropDef;
import io.github.asdru22.fridium.content.props.Props;
import io.github.asdru22.fridium.physics.Collision;
import io.github.asdru22.fridium.physics.Ground;
import io.github.asdru22.fridium.physics.Hitbox;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The play area: a grid of tiles, each a stack of {@link BlockState blocks} from h = 0 up, so a plain floor tile is one
 * block whose top is at {@link #FLOOR_H}; every extra block raises the top by its height. What of a tile is in the way
 * depends on the {@link io.github.asdru22.fridium.content.blocks.BlockShape shapes} of its blocks: one walks past a
 * trunk, and gets over a barrier at no height. Nobody enters a tile with no block at all, a hole in the map. A stack may
 * hold {@link BlockDef#air air} under its top, so blocks above float, and actors walk under them where the gap is tall
 * enough: see {@link #floor} and {@link #ceiling}. A {@link BlockDef#flat flat} block on top, such as a bush, is only to
 * be seen. Tile (f, g) covers world positions within half a tile of (f, g). Nobody enters what is
 * outside the grid. How actors move through it is up to {@link Collision}. {@link Marker Markers} say where things appear when it
 * starts, mobs from the level's {@link SpawnPool spawn pools}, and {@link PlacedProp props} what stands on it. The host
 * sends it to every client as {@link LevelFormat JSON}, which is also how maps are saved. Its size, markers, props and
 * pools never change; a tile may, while it is played ({@link #change}).
 */
public final class Level implements Ground {
    /**
     * Blocks a wall rises above the floor in {@link #parse}.
     */
    public static final int WALL_BLOCKS = 1;
    /**
     * What {@link #parse} makes its {@code D} doors name, and generated terrain its door: no exit, so in a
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
    private final List<Marker> markers;
    private final Map<MarkerKind, List<Marker>> byKind;
    private final List<PlacedProp> props;
    private final Map<PropDef, List<PlacedProp>> byProp;
    private final Map<String, SpawnPool> pools;
    private final Array<Vector2> heroSpawns;
    /**
     * Every door's tile, in map order.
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
        maxBlocks = highest() - FLOOR_H;
        pools = Collections.unmodifiableMap(new LinkedHashMap<>(b.pools));
        markers = List.copyOf(b.markers);
        byKind = new EnumMap<>(MarkerKind.class);
        for (var kind : MarkerKind.values()) byKind.put(kind, new ArrayList<>());
        for (var marker : markers) {
            checkInside(marker);
            if (marker.kind().ref == Ref.POOL && !pools.containsKey(marker.ref()))
                throw new IllegalArgumentException("Marker names unknown spawn pool " + marker.ref());
            byKind.get(marker.kind()).add(marker);
        }
        byKind.replaceAll((kind, list) -> List.copyOf(list));
        props = List.copyOf(b.props);
        props.forEach(this::checkInside);
        byProp = props.stream().collect(Collectors.groupingBy(PlacedProp::prop, Collectors.toUnmodifiableList()));
        heroSpawns = new Array<>();
        for (var spawn : byKind.get(MarkerKind.HERO)) heroSpawns.add(new Vector2(spawn.f(), spawn.g()));
        doors = new Array<>();
        for (var door : props(Props.DOOR)) doors.add(new Vector2(door.f(), door.g()));
        // A level with neither hero spawns nor doors still has somewhere to stand.
        if (heroSpawns.isEmpty() && doors.isEmpty()) standable = firstFloor();
    }

    private void checkInside(Placed thing) {
        if (!inside(thing.f(), thing.g()))
            throw new IllegalArgumentException("A " + thing.id() + " outside the level at " + thing.f() + ", " + thing.g());
    }

    /**
     * See {@link #copy}.
     */
    private Level(Level other) {
        width = other.width;
        height = other.height;
        columns = other.columns.clone();
        maxBlocks = other.maxBlocks;
        standable = other.standable;
        // What never changes is shared.
        pools = other.pools;
        markers = other.markers;
        byKind = other.byKind;
        props = other.props;
        byProp = other.byProp;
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
     * @throws IllegalArgumentException if the tile is outside the grid, its blocks do not stack ({@link TileStack}), or
     *                                  it leaves a level with no hero spawn and no door without a tile to stand on; the
     *                                  level is then as it was
     */
    public void change(TileChange change) {
        int f = change.f(), g = change.g();
        if (!inside(f, g)) throw new IllegalArgumentException("Tile outside the level at " + f + ", " + g);
        var column = column(f, g, change.blocks());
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
        maxBlocks = highest() - FLOOR_H;
    }

    /**
     * Whether {@code change} would make its tile other than it is.
     */
    public boolean differs(TileChange change) {
        return !column(change.f(), change.g()).equals(change.blocks());
    }

    /**
     * Height of the highest thing one points at on any tile, at least {@link #FLOOR_H}.
     */
    private float highest() {
        float highest = FLOOR_H;
        for (var column : columns) highest = Math.max(highest, column.pointedTop());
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
                    case 'P' -> put(b, stack, new Marker(MarkerKind.HERO, f, g));
                    case 'O' -> put(b, stack, new Marker(MarkerKind.MOB, f, g, PARSED_POOL));
                    case 'I' -> put(b, stack, new Marker(MarkerKind.ITEM, f, g));
                    case 'C' -> put(b, stack, new PlacedProp(Props.CHEST, f, g));
                    case 'D' -> put(b, stack, new PlacedProp(Props.DOOR, f, g, PARSED_DOOR));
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

    private static void put(Builder b, List<BlockState> stack, Placed thing) {
        stack.add(Blocks.GRASS.state());
        b.put(thing);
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
     * The highest block of tile (f, g) that players see as ground, what lies {@link BlockDef#flat flat} on it left out,
     * or null where the map ends for them: outside the grid, over a hole, and where every block is
     * {@link BlockDef#hidden hidden}, like the invisible wall around open land.
     */
    public BlockState highestDrawn(int f, int g) {
        for (var block : column(f, g).reversed()) if (!block.block().hidden() && !block.block().flat()) return block;
        return null;
    }

    /**
     * Blocks the ground on tile (f, g) is above the floor block, see {@link #top}; 0 outside the grid, -1 for a hole.
     */
    public float blocks(int f, int g) {
        return top(f, g) - FLOOR_H;
    }

    /**
     * The most blocks anything one points at is above the floor block: ground, walls included, and vases.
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
    public float floor(int tf, int tg, float f, float g, float radius, float h) {
        return inside(tf, tg) ? columns[index(tf, tg)].floor(f - tf, g - tg, radius, h) : Float.NaN;
    }

    @Override
    public float ceiling(int tf, int tg, float f, float g, float radius, float h) {
        return inside(tf, tg) ? columns[index(tf, tg)].ceiling(f - tf, g - tg, radius, h) : Float.NEGATIVE_INFINITY;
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

    @Override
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
     * Height of the middle of the block that an attack does something to, such as a vase, which the point (f, g) at
     * height {@code h} is in; NaN if it is in none.
     */
    public float strikableMiddle(float f, float g, float h) {
        int tf = Ground.tile(f), tg = Ground.tile(g);
        return inside(tf, tg) ? columns[index(tf, tg)].strikableMiddle(f - tf, g - tg, h) : Float.NaN;
    }

    @Override
    public float landing(float f, float g, float h) {
        int tf = Ground.tile(f), tg = Ground.tile(g);
        if (!inside(tf, tg)) return FLOOR_H;
        // Nothing lands below the map.
        float from = Math.max(h, Collision.EPSILON), top = blockTop(tf, tg, from);
        float floor = Float.isFinite(top) ? top : floor(tf, tg, from);
        return Float.isNaN(floor) ? FLOOR_H : floor;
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
            float h = Collision.stand(this, Hitbox.ACTOR, i % width, i / width);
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
     * All the map places: every marker, then every prop.
     */
    public List<Placed> placed() {
        return Stream.<Placed>concat(markers.stream(), props.stream()).toList();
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

    /**
     * Every prop the map places, in the order they were added.
     */
    public List<PlacedProp> props() {
        return props;
    }

    /**
     * Those of {@link #props} that are a {@code prop}.
     */
    public List<PlacedProp> props(PropDef prop) {
        return byProp.getOrDefault(prop, List.of());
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
     * Collects a level's tiles, markers, props and pools, then checks them in {@link #build}: every tile starts a hole.
     */
    public static final class Builder {
        private final int width;
        private final int height;
        private final TileStack[] columns;
        private final List<Marker> markers = new ArrayList<>();
        private final List<PlacedProp> props = new ArrayList<>();
        private final Map<String, SpawnPool> pools = new LinkedHashMap<>();

        private Builder(int width, int height) {
            if (width < 1 || height < 1) throw new IllegalArgumentException("Level must be at least 1x1");
            this.width = width;
            this.height = height;
            columns = new TileStack[width * height];
            Arrays.fill(columns, TileStack.HOLE);
        }

        /**
         * Sets the blocks of tile (f, g), bottom first, which must stack ({@link TileStack}).
         */
        public Builder column(int f, int g, List<BlockState> stack) {
            if (f < 0 || g < 0 || f >= width || g >= height)
                throw new IllegalArgumentException("Tile outside the level at " + f + ", " + g);
            columns[g * width + f] = Level.column(f, g, stack);
            return this;
        }

        public Builder mark(Marker marker) {
            markers.add(marker);
            return this;
        }

        public Builder place(PlacedProp prop) {
            props.add(prop);
            return this;
        }

        /**
         * Adds {@code thing}, whichever it is.
         */
        public Builder put(Placed thing) {
            return switch (thing) {
                case Marker marker -> mark(marker);
                case PlacedProp prop -> place(prop);
            };
        }

        public Builder pool(SpawnPool pool) {
            if (pools.put(pool.name(), pool) != null)
                throw new IllegalArgumentException("Duplicate spawn pool " + pool.name());
            return this;
        }

        /**
         * @throws IllegalArgumentException if a marker or prop is outside the grid, or one names a pool the level lacks, or
         *                                  there is nowhere to stand
         */
        public Level build() {
            return new Level(this);
        }
    }
}
