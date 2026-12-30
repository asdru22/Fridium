package io.github.asdru22.fridium.content.level;

import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import com.badlogic.gdx.utils.SerializationException;
import io.github.asdru22.fridium.content.blocks.BlockState;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.decos.DecoDef;
import io.github.asdru22.fridium.content.decos.Decos;
import io.github.asdru22.fridium.content.enemies.Enemies;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * A {@link Level} as JSON: how maps are saved and how the host sends its level to clients. Each grid cell is one
 * character ({@link CellCodec}) indexing a palette, so a map stays small however long its block and deco ids grow. {@code tiles} lists every kind
 * of tile the map uses: its block ids bottom first, separated by spaces; "" is a hole. {@code rows} reads like the
 * map seen from above with g pointing up, as {@link Level#parse}: the first row has the highest g, and each character
 * of a row is the index in {@code tiles} of a tile along f. {@code decos} lists every decoration the map uses, "" for none,
 * and {@code decoRows}, laid out as {@code rows}, picks one per tile; maps without them have no decorations. Palettes
 * name content by id, so a map stays readable and survives new blocks and enemies. Index 0 of each palette is written
 * as "", so 0 always means nothing there. Older maps wrote each row as an array of numbers; those still read. A
 * block that comes in variants names the one it is, as {@code grass_path[ne]}. The tiles of a map with an older
 * {@code format}, or none, are made of other blocks ({@link OldStacks}).
 * <pre>
 * { "format": 2, "width": 2, "height": 1,
 *   "tiles": [ "", "grass", "dirt grass" ],
 *   "rows": [ "12" ],
 *   "decos": [ "", "bush" ],
 *   "decoRows": [ "01" ],
 *   "pools": [ { "name": "orcs", "mobs": [ { "enemy": "orc", "weight": 1 } ] } ],
 *   "markers": [ { "kind": "hero", "f": 0, "g": 0 }, { "kind": "mob", "f": 1, "g": 0, "pool": "orcs" } ] }
 * </pre>
 * A marker that names something writes it under its kind's {@link MarkerKind.Ref#key}: a mob its pool, a door the
 * exit it is, {@code { "kind": "door", "f": 0, "g": 0, "to": "main" }}. A map that may be a room of the run says
 * where ({@link RoomPlacement}) as {@code "room": { "slot": "boss", "from": 1, "to": 0, "weight": 1 }}; nothing, or
 * null, is nowhere. It is no part of the {@link Level}: {@link #placement} reads it. Older maps named slots
 * of rooms that are always generated now ({@link RoomPlacement.Slot#retired}), or wrote {@code "depth": 3} instead: they
 * read as going nowhere, and lose the block when saved again.
 */
public final class LevelFormat {
    /**
     * What {@code format} a map is written with now. {@link OldStacks} says what came with which.
     */
    static final int FORMAT = 2;
    /**
     * Arrays and objects shorter than this many characters are written on one line, so each row of tiles is one.
     */
    private static final int SINGLE_LINE = 2000;

    /**
     * A grid's array as pretty printed: all on one line, since it holds no arrays or objects.
     */
    private static final Pattern GRID = Pattern.compile("(\\\"(?:rows|decoRows)\\\": )\\[\\s*(\\\".*\\\")\\s*]");

    private LevelFormat() {
    }

    /**
     * {@code level} laid out for people to read, one row of tiles per line, as maps are saved.
     */
    public static String write(Level level) {
        return write(level, null);
    }

    /**
     * {@link #write(Level)} with the map's {@code room} block; null for none.
     */
    public static String write(Level level, RoomPlacement placement) {
        var settings = new JsonValue.PrettyPrintSettings();
        settings.outputType = JsonWriter.OutputType.json;
        settings.singleLineColumns = SINGLE_LINE;
        var file = file(level);
        file.room = placement == null ? null : RoomFile.of(placement);
        var text = json().prettyPrint(file, settings);
        return GRID.matcher(text).replaceAll(grid -> Matcher.quoteReplacement(
            grid.group(1) + "[\n\t" + grid.group(2).replaceAll(",\\s*", ",\n\t") + "\n]"));
    }

    /**
     * {@code level} without spaces, as the host sends it.
     */
    public static String writeCompact(Level level) {
        return json().toJson(file(level));
    }

    private static LevelFile file(Level level) {
        var file = new LevelFile();
        file.format = FORMAT;
        file.width = level.width();
        file.height = level.height();
        var tiles = new Palette();
        var decos = new Palette();
        var cells = new int[level.height()][level.width()];
        var decoCells = new int[level.height()][level.width()];
        boolean decorated = false;
        for (int g = 0; g < level.height(); g++) {
            int row = level.height() - 1 - g;
            for (int f = 0; f < level.width(); f++) {
                cells[row][f] = tiles.index(ids(level.column(f, g)));
                var deco = level.deco(f, g);
                if (deco != null) {
                    decoCells[row][f] = decos.index(deco.id());
                    decorated = true;
                }
            }
        }
        file.tiles = tiles.ids();
        file.rows = rows(cells, file.tiles.length);
        if (decorated) {
            file.decos = decos.ids();
            file.decoRows = rows(decoCells, file.decos.length);
        }
        file.pools = level.pools().stream().map(pool -> {
            var p = new PoolFile();
            p.name = pool.name();
            p.mobs = pool.entries().stream().map(entry -> {
                var e = new MobFile();
                e.enemy = entry.enemy().id();
                e.weight = entry.weight();
                return e;
            }).toArray(MobFile[]::new);
            return p;
        }).toArray(PoolFile[]::new);
        file.markers = level.markers().stream().map(marker -> {
            var m = new MarkerFile();
            m.kind = marker.kind().id;
            m.f = marker.f();
            m.g = marker.g();
            // Left out when it is the fallback, so a map that names nothing is written, and pinned, as before.
            m.ref = Objects.equals(marker.ref(), marker.kind().fallback) ? null : marker.ref();
            m.turn = marker.turn();
            return m;
        }).toArray(MarkerFile[]::new);
        return file;
    }

    private static Row[] rows(int[][] cells, int kinds) {
        return Arrays.stream(cells).map(row -> new Row(CellCodec.encode(row, kinds))).toArray(Row[]::new);
    }

    /**
     * @throws IllegalArgumentException if {@code text} is not a valid level
     */
    public static Level read(String text) {
        LevelFile file;
        try {
            file = json().fromJson(LevelFile.class, text);
        } catch (SerializationException e) {
            throw new IllegalArgumentException("Not a level: " + e.getMessage(), e);
        }
        if (file == null || file.rows == null || file.rows.length != file.height)
            throw new IllegalArgumentException("Level needs " + (file == null ? "rows" : file.height + " rows"));
        if (file.decoRows != null && file.decoRows.length != file.height)
            throw new IllegalArgumentException("Level needs " + file.height + " deco rows");
        var tiles = new ArrayList<List<BlockState>>();
        if (file.tiles != null)
            for (var ids : file.tiles) tiles.add(OldStacks.read(ids, file.format));
        var decos = new ArrayList<DecoDef>();
        if (file.decos != null)
            for (var id : file.decos) decos.add(id == null || id.isBlank() ? null : Decos.byId(id.trim()));
        var b = Level.builder(file.width, file.height);
        for (int r = 0; r < file.height; r++) {
            int g = file.height - 1 - r;
            var row = row(file.rows, r, file.width, "Level row");
            for (int f = 0; f < file.width; f++) b.column(f, g, entry(tiles, row[f], "tile", "Level row " + r));
            if (file.decoRows == null) continue;
            var decoRow = row(file.decoRows, r, file.width, "Deco row");
            for (int f = 0; f < file.width; f++) {
                var deco = entry(decos, decoRow[f], "deco", "Deco row " + r);
                if (deco != null) b.deco(f, g, deco);
            }
        }
        if (file.pools != null) {
            for (var p : file.pools) {
                var entries = new ArrayList<SpawnPool.Entry>();
                if (p.mobs != null)
                    for (var mob : p.mobs) entries.add(new SpawnPool.Entry(Enemies.byId(mob.enemy), mob.weight));
                b.pool(new SpawnPool(p.name, entries));
            }
        }
        if (file.markers != null) {
            for (var m : file.markers) {
                b.mark(new Marker(MarkerKind.byId(m.kind), m.f, m.g, m.ref, m.turn));
            }
        }
        return b.build();
    }

    /**
     * Where the map {@code text} may go in a run, if it says.
     *
     * @throws IllegalArgumentException if {@code text} is not JSON or its room block names no valid place
     */
    public static Optional<RoomPlacement> placement(String text) {
        try {
            var root = new JsonReader().parse(text);
            if (root == null) throw new IllegalArgumentException("Not a level: empty");
            var room = root.get("room");
            if (room == null || room.isNull()) return Optional.empty();
            var slot = room.getString("slot", null);
            if (RoomPlacement.Slot.retired(slot)) return Optional.empty();
            return Optional.of(new RoomPlacement(RoomPlacement.Slot.byId(slot), room.getInt("from", 1),
                room.getInt("to", RoomPlacement.NO_LIMIT), room.getInt("weight", 1)));
        } catch (SerializationException e) {
            throw new IllegalArgumentException("Not a level: " + e.getMessage(), e);
        }
    }

    private static int[] row(Row[] rows, int r, int width, String what) {
        var row = rows[r];
        try {
            if (row != null && row.text != null) return CellCodec.decode(row.text, width);
            if (row == null || row.numbers.length != width)
                throw new IllegalArgumentException("not " + width + " wide");
            return row.numbers;
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(what + " " + r + ": " + e.getMessage(), e);
        }
    }

    /**
     * Entry {@code index} of {@code palette}; a palette entry of nothing (a hole, no decoration) may be null.
     *
     * @throws IllegalArgumentException if the palette has no such entry
     */
    private static <T> T entry(List<T> palette, int index, String what, String where) {
        if (index < 0 || index >= palette.size())
            throw new IllegalArgumentException(where + ": no " + what + " number " + index + " in the palette");
        return palette.get(index);
    }

    /**
     * Ids of {@code stack}, bottom first, separated by spaces; "" for a hole.
     */
    static String ids(List<BlockState> stack) {
        return stack.stream().map(BlockState::id).collect(Collectors.joining(" "));
    }

    /**
     * The blocks {@link #ids} wrote.
     *
     * @throws IllegalArgumentException for an unknown id
     */
    static List<BlockState> stack(String ids) {
        var stack = new ArrayList<BlockState>();
        if (ids == null || ids.isBlank()) return stack;
        for (var id : ids.trim().split("\\s+")) stack.add(Blocks.state(id));
        return stack;
    }

    private static Json json() {
        var json = new Json(JsonWriter.OutputType.json);
        json.setUsePrototypes(false);
        json.setIgnoreUnknownFields(true);
        json.setSerializer(Row.class, new RowSerializer());
        return json;
    }

    /**
     * Numbers ids in the order they are first met, after "" at 0.
     */
    private static final class Palette {
        private final Map<String, Integer> indices = new LinkedHashMap<>();

        Palette() {
            indices.put("", 0);
        }

        int index(String id) {
            return indices.computeIfAbsent(id, k -> indices.size());
        }

        String[] ids() {
            return indices.keySet().toArray(String[]::new);
        }
    }

    // What the JSON holds, as Json reads and writes it: public fields and no-argument constructors.

    public static final class LevelFile {
        /**
         * {@link LevelFormat#FORMAT} as the map was written; 0 for one older than that.
         */
        public int format;
        public int width, height;
        /**
         * Where the map may go in a run; null for nowhere. Read by {@link LevelFormat#placement}.
         */
        public RoomFile room;
        /**
         * Palette of tiles: block ids bottom first, separated by spaces; "" is a hole.
         */
        public String[] tiles;
        /**
         * Index in {@link #tiles} of each tile, highest g first.
         */
        public Row[] rows;
        /**
         * Palette of decorations by id; "" is none.
         */
        public String[] decos;
        /**
         * Index in {@link #decos} of each tile's decoration, laid out as {@link #rows}.
         */
        public Row[] decoRows;
        public PoolFile[] pools;
        public MarkerFile[] markers;
    }

    /**
     * A {@link RoomPlacement} as written.
     */
    public static final class RoomFile {
        public String slot;
        public int from, to, weight;

        private static RoomFile of(RoomPlacement placement) {
            var file = new RoomFile();
            file.slot = placement.slot().id;
            file.from = placement.from();
            file.to = placement.to();
            file.weight = placement.weight();
            return file;
        }
    }

    /**
     * One row of a grid: {@link CellCodec} text, or the numbers an older map holds instead.
     */
    public static final class Row {
        private final String text;
        private final int[] numbers;

        private Row(String text) {
            this.text = text;
            this.numbers = null;
        }

        private Row(int[] numbers) {
            this.text = null;
            this.numbers = numbers;
        }
    }

    /**
     * A row is a bare JSON value, not an object, and only ever written as text.
     */
    @SuppressWarnings("rawtypes") // Json.Serializer declares a raw Class; a Class<?> parameter would not override it
    private static final class RowSerializer implements Json.Serializer<Row> {
        @Override
        public void write(Json json, Row row, Class knownType) {
            json.writeValue(row.text);
        }

        @Override
        public Row read(Json json, JsonValue data, Class type) {
            if (data.isNull()) return null;
            return data.isString() ? new Row(data.asString()) : new Row(data.asIntArray());
        }
    }

    public static final class PoolFile {
        public String name;
        public MobFile[] mobs;
    }

    public static final class MobFile {
        public String enemy;
        public int weight;
    }

    /**
     * A marker, written with its ref under the key its kind's {@link MarkerKind.Ref} names, and that key only, so
     * a new kind of ref needs no field here. Keys of other refs are ignored when read.
     */
    public static final class MarkerFile implements Json.Serializable {
        public String kind;
        public int f, g;
        /**
         * What the marker names; null when its kind names nothing.
         */
        public String ref;
        /**
         * {@link Marker#turn}; written only when not 0.
         */
        public int turn;

        @Override
        public void write(Json json) {
            json.writeValue("kind", kind);
            json.writeValue("f", f);
            json.writeValue("g", g);
            var key = key(kind);
            if (key != null && ref != null) json.writeValue(key, ref);
            if (turn != 0) json.writeValue("turn", turn);
        }

        @Override
        public void read(Json json, JsonValue data) {
            kind = data.getString("kind", null);
            f = data.getInt("f", 0);
            g = data.getInt("g", 0);
            var key = key(kind);
            ref = key == null ? null : data.getString(key, null);
            turn = data.getInt("turn", 0);
        }

        /**
         * The key {@code kind}'s ref is written under; null for a kind naming nothing, or an unknown kind, which
         * {@link LevelFormat#read} refuses.
         */
        private static String key(String kind) {
            for (var k : MarkerKind.values()) if (k.id.equals(kind)) return k.ref.key;
            return null;
        }
    }
}
