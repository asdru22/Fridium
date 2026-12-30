package io.github.asdru22.fridium.editor;

import io.github.asdru22.fridium.content.blocks.BlockDef;
import io.github.asdru22.fridium.content.blocks.BlockState;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.blocks.Edge;
import io.github.asdru22.fridium.content.enemies.EnemyDef;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.Placed;
import io.github.asdru22.fridium.content.level.Ref;
import io.github.asdru22.fridium.content.level.RoomPlacement;
import io.github.asdru22.fridium.content.level.SpawnPool;
import io.github.asdru22.fridium.content.level.TileStack;

import java.util.*;

/**
 * The map the creative mode edits: a canvas of tiles larger than the level, so it can grow in any direction, each a
 * stack of blocks; at most one {@link Placed marker or prop} per tile; the spawn pools mob markers name, each an enemy weight
 * table; and where in a run the map may go, if anywhere ({@link RoomPlacement}). {@link #toLevel} cuts the canvas down to what was built. A block taken from under others leaves
 * {@link Blocks#AIR}, so those float; a stack is never topped by air, as {@link Level} needs. A block that joins its
 * neighbours, such as a path, does so as it is put down, and those around it as one comes or goes ({@link #joined}).
 * Those of a loaded map stay as they were saved until then. What is {@link BlockDef#flat flat}, such as a bush, makes way
 * for whatever is put on it, and goes with the block it lies on.
 */
public final class EditorMap {
    /**
     * Smallest canvas side, in tiles.
     */
    public static final int MIN_CANVAS = 32;
    /**
     * Empty tiles around a loaded level, to build outward.
     */
    public static final int MARGIN = 8;
    /**
     * Most blocks a stack may have.
     */
    public static final int MAX_STACK = 12;
    /**
     * Side of the grass floor a new map starts with.
     */
    private static final int NEW_FLOOR = 16;
    private static final String POOL_PREFIX = "pool";

    private final int width;
    private final int height;
    private final List<List<BlockState>> columns;
    private final Map<Integer, Placed> things = new LinkedHashMap<>();
    /**
     * Each pool's weight per enemy, by name, in the order they were made; a weight is at least 1.
     */
    private final Map<String, Map<EnemyDef, Integer>> pools = new LinkedHashMap<>();
    /**
     * Null while the map is no room of a run.
     */
    private RoomPlacement placement;

    private EditorMap(int width, int height) {
        this.width = width;
        this.height = height;
        columns = new ArrayList<>(width * height);
        for (int i = 0; i < width * height; i++) columns.add(new ArrayList<>());
    }

    /**
     * A grass floor in the middle of an empty canvas, with nothing placed and no pools.
     */
    public static EditorMap blank() {
        var map = new EditorMap(MIN_CANVAS, MIN_CANVAS);
        int start = (MIN_CANVAS - NEW_FLOOR) / 2;
        for (int f = start; f < start + NEW_FLOOR; f++) {
            for (int g = start; g < start + NEW_FLOOR; g++) map.column(f, g).add(Blocks.GRASS.state());
        }
        return map;
    }

    /**
     * {@code level} in the middle of a canvas with at least {@link #MARGIN} empty tiles around it.
     */
    public static EditorMap of(Level level) {
        var map = new EditorMap(Math.max(MIN_CANVAS, level.width() + 2 * MARGIN),
            Math.max(MIN_CANVAS, level.height() + 2 * MARGIN));
        int df = (map.width - level.width()) / 2, dg = (map.height - level.height()) / 2;
        for (int f = 0; f < level.width(); f++) {
            for (int g = 0; g < level.height(); g++) map.column(f + df, g + dg).addAll(level.column(f, g));
        }
        for (var pool : level.pools()) {
            var weights = new LinkedHashMap<EnemyDef, Integer>();
            for (var entry : pool.entries()) weights.merge(entry.enemy(), entry.weight(), Integer::sum);
            map.pools.put(pool.name(), weights);
        }
        for (var thing : level.placed()) map.put(thing.moved(df, dg));
        return map;
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    public boolean inside(int f, int g) {
        return f >= 0 && g >= 0 && f < width && g < height;
    }

    /**
     * The blocks of tile (f, g), bottom first; empty outside the canvas. Do not change it: use {@link #place} and
     * {@link #breakTop}.
     */
    public List<BlockState> stack(int f, int g) {
        return inside(f, g) ? List.copyOf(column(f, g)) : List.of();
    }

    /**
     * Whether tile (f, g) has blocks, but nobody ever stands on them, as under a barrier.
     */
    public boolean walled(int f, int g) {
        return inside(f, g) && !column(f, g).isEmpty() && new TileStack(column(f, g)).closed();
    }

    /**
     * Height of the top of tile (f, g): 0 for a hole.
     */
    public float top(int f, int g) {
        float top = 0;
        if (inside(f, g)) for (var block : column(f, g)) top += block.block().height();
        return top;
    }

    /**
     * Stacks {@code block} on tile (f, g), {@link #joined}, as {@link #placeAt} does. False, changing nothing, where it
     * cannot go.
     */
    public boolean place(int f, int g, BlockState block) {
        return inside(f, g) && placeAt(f, g, ground(column(f, g)), block);
    }

    /**
     * How many blocks {@code stack} has without a {@link BlockDef#flat flat} one on top: the place of whatever is put on
     * it.
     */
    private static int ground(List<BlockState> stack) {
        return !stack.isEmpty() && stack.getLast().block().flat() ? stack.size() - 1 : stack.size();
    }

    /**
     * Takes the top block off tile (f, g); false if it has none.
     */
    public boolean breakTop(int f, int g) {
        return inside(f, g) && breakAt(f, g, column(f, g).size() - 1);
    }

    /**
     * Takes block {@code index} (bottom is 0) off tile (f, g). Under other blocks it leaves {@link Blocks#AIR}, so
     * they float where they are; on top, the air under it goes too. What lies {@link BlockDef#flat flat} on it goes
     * with it. False if there is no such block, or it is air.
     */
    public boolean breakAt(int f, int g, int index) {
        if (!inside(f, g)) return false;
        var stack = column(f, g);
        if (index < 0 || index >= stack.size() || stack.get(index).block().air()) return false;
        if (index + 1 < stack.size() && stack.get(index + 1).block().flat()) stack.remove(index + 1);
        if (index < stack.size() - 1) {
            joinAround(f, g, index, stack.set(index, Blocks.AIR.state()));
            return true;
        }
        var taken = stack.removeLast();
        while (!stack.isEmpty() && stack.getLast().block().air()) stack.removeLast();
        joinAround(f, g, index, taken);
        return true;
    }

    /**
     * Height at which {@code block} would go if put in place {@code slot} (bottom is 0) of tile (f, g): into that
     * place if it is air; above the stack, floating over air put under it, if the place is higher than the stack;
     * else, the place being taken, on top of the stack. A {@link BlockDef#flat flat} block on top makes way for it, and
     * a flat one itself never floats. NaN where it cannot go: outside the canvas, a half or flat block under
     * others, past {@link #MAX_STACK}, a flat one over a hole or where the same lies already, or anything else over a
     * block that {@link BlockDef#capsStack caps} the stack.
     */
    public float landing(int f, int g, int slot, BlockDef block) {
        if (!inside(f, g)) return Float.NaN;
        var stack = column(f, g);
        if (fillsGap(stack, slot)) {
            if (block.capsStack()) return Float.NaN;
            float h = 0;
            for (int i = 0; i < slot; i++) h += stack.get(i).block().height();
            return h;
        }
        int ground = ground(stack), at = indexFor(stack, slot, block);
        if (at >= MAX_STACK) return Float.NaN;
        if (block.flat() ? ground == 0 || ground < stack.size() && stack.getLast().block() == block
            : ground > 0 && stack.get(ground - 1).block().capsStack()) return Float.NaN;
        // Every place under the top holds a whole block or air, so each added air place is one block tall.
        return top(f, g) + (at - ground);
    }

    /**
     * Puts {@code block}, {@link #joined}, in place {@code slot} of tile (f, g) as {@link #landing} says; false,
     * changing nothing, where it cannot go.
     */
    public boolean placeAt(int f, int g, int slot, BlockState block) {
        if (Float.isNaN(landing(f, g, slot, block.block()))) return false;
        var stack = column(f, g);
        int index = indexFor(stack, slot, block.block());
        if (index >= stack.size() && ground(stack) < stack.size()) stack.removeLast();
        while (stack.size() < index) stack.add(Blocks.AIR.state());
        put(f, g, index, block);
        return true;
    }

    /**
     * Where in {@code stack} {@code block}, meant for place {@code slot}, goes: there if it is a gap or above the stack,
     * else on top.
     */
    private static int indexFor(List<BlockState> stack, int slot, BlockDef block) {
        if (fillsGap(stack, slot)) return slot;
        return block.flat() ? ground(stack) : Math.max(slot, ground(stack));
    }

    /**
     * What {@code block} becomes when put in place {@code slot} of tile (f, g), as {@link #placeAt} does: itself, unless
     * it joins its neighbours, such as a path, which leads to every one beside it, and to a bridge that points at it.
     * Only blocks at the same height join.
     */
    public BlockState joined(int f, int g, int slot, BlockState block) {
        return inside(f, g) ? fitting(f, g, indexFor(column(f, g), slot, block.block()), block) : block;
    }

    private BlockState fitting(int f, int g, int index, BlockState block) {
        int edges = 0;
        for (var edge : Edge.values()) {
            var beside = block(f + edge.df, g + edge.dg, index);
            if (beside != null && beside.meets(edge.opposite())) edges |= edge.bit();
        }
        return block.fitting(edges);
    }

    /**
     * Makes {@code block} block {@code index} of tile (f, g), in a gap, on top or in place of what lies flat there, and
     * joins it and those around it.
     */
    private void put(int f, int g, int index, BlockState block) {
        var stack = column(f, g);
        var placed = fitting(f, g, index, block);
        if (index < stack.size()) stack.set(index, placed);
        else stack.add(placed);
        joinAround(f, g, index, placed);
    }

    /**
     * Fits the neighbours of block {@code index} of tile (f, g) to what is there now, those that {@code changed}, which
     * came or went there, meets.
     */
    private void joinAround(int f, int g, int index, BlockState changed) {
        for (var edge : Edge.values()) {
            int bf = f + edge.df, bg = g + edge.dg;
            var beside = block(bf, bg, index);
            if (beside != null && changed.meets(edge)) column(bf, bg).set(index, fitting(bf, bg, index, beside));
        }
    }

    /**
     * Block {@code index} of tile (f, g), bottom 0; null for none.
     */
    private BlockState block(int f, int g, int index) {
        return inside(f, g) && index < column(f, g).size() ? column(f, g).get(index) : null;
    }

    private static boolean fillsGap(List<BlockState> stack, int slot) {
        return slot >= 0 && slot < stack.size() && stack.get(slot).block().air();
    }

    /**
     * A copy of everything that can change, for {@link #restore}.
     */
    public Snapshot snapshot() {
        var cols = new ArrayList<List<BlockState>>(columns.size());
        for (var c : columns) cols.add(new ArrayList<>(c));
        var poolCopy = new LinkedHashMap<String, Map<EnemyDef, Integer>>();
        pools.forEach((name, weights) -> poolCopy.put(name, new LinkedHashMap<>(weights)));
        return new Snapshot(cols, new LinkedHashMap<>(things), poolCopy, placement);
    }

    /**
     * Puts the map back as it was when {@code s} was taken.
     */
    public void restore(Snapshot s) {
        for (int i = 0; i < columns.size(); i++) {
            columns.get(i).clear();
            columns.get(i).addAll(s.columns.get(i));
        }
        things.clear();
        things.putAll(s.things);
        pools.clear();
        s.pools.forEach((name, weights) -> pools.put(name, new LinkedHashMap<>(weights)));
        placement = s.placement;
    }

    /**
     * The map's state at one moment, opaque.
     */
    public static final class Snapshot {
        private final List<List<BlockState>> columns;
        private final Map<Integer, Placed> things;
        private final Map<String, Map<EnemyDef, Integer>> pools;
        private final RoomPlacement placement;

        private Snapshot(List<List<BlockState>> columns, Map<Integer, Placed> things,
                         Map<String, Map<EnemyDef, Integer>> pools, RoomPlacement placement) {
            this.columns = columns;
            this.things = things;
            this.pools = pools;
            this.placement = placement;
        }
    }

    /**
     * The marker or prop on tile (f, g), or null.
     */
    public Placed thing(int f, int g) {
        return inside(f, g) ? things.get(index(f, g)) : null;
    }

    /**
     * Every marker and prop.
     */
    public Collection<Placed> things() {
        return things.values();
    }

    /**
     * Puts {@code thing} on its tile, replacing what is placed there. False outside the canvas, or for a pool that does not
     * exist.
     */
    public boolean put(Placed thing) {
        if (!inside(thing.f(), thing.g())) return false;
        if (thing.what() == Ref.POOL && !pools.containsKey(thing.ref())) return false;
        things.put(index(thing.f(), thing.g()), thing);
        return true;
    }

    /**
     * Takes what is placed off tile (f, g); false if nothing is.
     */
    public boolean take(int f, int g) {
        return inside(f, g) && things.remove(index(f, g)) != null;
    }

    /**
     * Where in a run the map may go; null for nowhere.
     */
    public RoomPlacement placement() {
        return placement;
    }

    public void placement(RoomPlacement placement) {
        this.placement = placement;
    }

    /**
     * Pool names, in the order they were made.
     */
    public List<String> pools() {
        return List.copyOf(pools.keySet());
    }

    /**
     * How often {@code enemy} spawns from {@code pool}, relative to its other enemies; 0 for never.
     */
    public int weight(String pool, EnemyDef enemy) {
        return weights(pool).map(weights -> weights.getOrDefault(enemy, 0)).orElse(0);
    }

    /**
     * Sets the weight of {@code enemy} in {@code pool}; 0 or less takes it out.
     */
    public void weight(String pool, EnemyDef enemy, int weight) {
        weights(pool).ifPresent(weights -> {
            if (weight > 0) weights.put(enemy, weight);
            else weights.remove(enemy);
        });
    }

    /**
     * The enemy put in {@code pool} first among those still in it; empty for an empty or unknown pool.
     */
    public Optional<EnemyDef> firstEnemy(String pool) {
        return weights(pool).flatMap(weights -> weights.keySet().stream().findFirst());
    }

    /**
     * The enemies of {@code pool} with their weights, if there is such a pool.
     */
    private Optional<Map<EnemyDef, Integer>> weights(String pool) {
        return Optional.ofNullable(pools.get(pool));
    }

    /**
     * Makes an empty pool with a name no other has, and returns that name.
     */
    public String addPool() {
        int n = 1;
        while (pools.containsKey(POOL_PREFIX + n)) n++;
        var name = POOL_PREFIX + n;
        pools.put(name, new LinkedHashMap<>());
        return name;
    }

    /**
     * Deletes {@code pool}; false, deleting nothing, while a marker names it.
     */
    public boolean removePool(String pool) {
        for (var thing : things.values()) if (thing.names(Ref.POOL, pool)) return false;
        return pools.remove(pool) != null;
    }

    /**
     * The level built here: the smallest rectangle holding every block, marker and prop, with every pool that has an
     * enemy.
     *
     * @throws IllegalArgumentException saying what is wrong, such as a marker over a hole or in a wall
     */
    public Level toLevel() {
        int f0 = width, g0 = height, f1 = -1, g1 = -1;
        for (int f = 0; f < width; f++) {
            for (int g = 0; g < height; g++) {
                if (column(f, g).isEmpty() && thing(f, g) == null) continue;
                f0 = Math.min(f0, f);
                g0 = Math.min(g0, g);
                f1 = Math.max(f1, f);
                g1 = Math.max(g1, g);
            }
        }
        if (f1 < 0) throw new IllegalArgumentException("Map is empty");
        var b = Level.builder(f1 - f0 + 1, g1 - g0 + 1);
        for (int f = f0; f <= f1; f++) {
            for (int g = g0; g <= g1; g++) b.column(f - f0, g - g0, column(f, g));
        }
        for (var entry : pools.entrySet()) {
            if (entry.getValue().isEmpty()) continue;
            var mobs = new ArrayList<SpawnPool.Entry>();
            entry.getValue().forEach((enemy, weight) -> mobs.add(new SpawnPool.Entry(enemy, weight)));
            b.pool(new SpawnPool(entry.getKey(), mobs));
        }
        for (var thing : things.values()) {
            if (column(thing.f(), thing.g()).isEmpty()) throw new IllegalArgumentException(thing.id() + " over a hole");
            if (walled(thing.f(), thing.g())) throw new IllegalArgumentException(thing.id() + " in a wall");
            if (thing.what() == Ref.POOL && pools.get(thing.ref()).isEmpty())
                throw new IllegalArgumentException("Pool " + thing.ref() + " has no mob");
            b.put(thing.moved(-f0, -g0));
        }
        return b.build();
    }

    private List<BlockState> column(int f, int g) {
        return columns.get(index(f, g));
    }

    private int index(int f, int g) {
        return g * width + f;
    }
}
