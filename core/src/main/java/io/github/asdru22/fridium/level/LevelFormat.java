package io.github.asdru22.fridium.level;

import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import com.badlogic.gdx.utils.SerializationException;
import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.content.blocks.BlockDef;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.decos.Decos;
import io.github.asdru22.fridium.content.enemies.Enemies;

import java.util.ArrayList;
import java.util.List;

/**
 * A {@link Level} as JSON: how maps are saved and how the host sends its level to clients. {@code rows} reads like
 * the map seen from above with g pointing up, as {@link Level#parse}: the first row has the highest g, and each cell
 * of a row is a tile along f, its block ids bottom first, separated by spaces; an empty cell is a hole. {@code decos}
 * lists the tiles with a decoration on top; maps without it have none. Content is
 * named by id, so a map stays readable and survives new blocks and enemies.
 * <pre>
 * { "width": 2, "height": 1,
 *   "rows": [ ["grass", "dirt grass"] ],
 *   "pools": [ { "name": "orcs", "mobs": [ { "enemy": "orc", "weight": 1 } ] } ],
 *   "markers": [ { "kind": "hero", "f": 0, "g": 0 }, { "kind": "mob", "f": 1, "g": 0, "pool": "orcs" } ],
 *   "decos": [ { "deco": "bush", "f": 1, "g": 0 } ] }
 * </pre>
 */
public final class LevelFormat {
    /**
     * Arrays and objects shorter than this many characters are written on one line, so each row of tiles is one.
     */
    private static final int SINGLE_LINE = 2000;

    private LevelFormat() {
    }

    /**
     * {@code level} laid out for people to read, one row of tiles per line, as maps are saved.
     */
    public static String write(Level level) {
        var settings = new JsonValue.PrettyPrintSettings();
        settings.outputType = JsonWriter.OutputType.json;
        settings.singleLineColumns = SINGLE_LINE;
        return json().prettyPrint(file(level), settings);
    }

    /**
     * {@code level} without spaces, as the host sends it.
     */
    public static String writeCompact(Level level) {
        return json().toJson(file(level));
    }

    private static LevelFile file(Level level) {
        var file = new LevelFile();
        file.width = level.width();
        file.height = level.height();
        file.rows = new String[level.height()][level.width()];
        var decos = new ArrayList<DecoFile>();
        for (int g = 0; g < level.height(); g++) {
            for (int f = 0; f < level.width(); f++) {
                var ids = new StringBuilder();
                for (var block : level.column(f, g)) {
                    if (!ids.isEmpty()) ids.append(' ');
                    ids.append(block.id());
                }
                file.rows[level.height() - 1 - g][f] = ids.toString();
                var deco = level.deco(f, g);
                if (deco != null) {
                    var d = new DecoFile();
                    d.deco = deco.id();
                    d.f = f;
                    d.g = g;
                    decos.add(d);
                }
            }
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
            m.pool = marker.pool();
            return m;
        }).toArray(MarkerFile[]::new);
        file.decos = decos.toArray(DecoFile[]::new);
        return file;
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
        var b = Level.builder(file.width, file.height);
        for (int r = 0; r < file.height; r++) {
            var row = file.rows[r];
            if (row == null || row.length != file.width)
                throw new IllegalArgumentException("Level row " + r + " is not " + file.width + " wide");
            for (int f = 0; f < file.width; f++) b.column(f, file.height - 1 - r, stack(row[f]));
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
                var kind = MarkerKind.byId(m.kind);
                b.mark(new Marker(kind, m.f, m.g, kind.pooled ? m.pool : null));
            }
        }
        if (file.decos != null) for (var d : file.decos) b.deco(d.f, d.g, Decos.byId(d.deco));
        return b.build();
    }

    private static List<BlockDef> stack(String ids) {
        var stack = new ArrayList<BlockDef>();
        if (ids == null || ids.isBlank()) return stack;
        for (var id : ids.trim().split("\\s+")) stack.add(Blocks.byId(id));
        return stack;
    }

    private static Json json() {
        var json = new Json(JsonWriter.OutputType.json);
        json.setUsePrototypes(false);
        json.setIgnoreUnknownFields(true);
        return json;
    }

    // What the JSON holds, as Json reads and writes it: public fields and no-argument constructors.

    public static final class LevelFile {
        public int width, height;
        public String[][] rows;
        public PoolFile[] pools;
        public MarkerFile[] markers;
        public DecoFile[] decos;
    }

    public static final class PoolFile {
        public String name;
        public MobFile[] mobs;
    }

    public static final class MobFile {
        public String enemy;
        public int weight;
    }

    public static final class MarkerFile {
        public String kind;
        public int f, g;
        public String pool;
    }

    public static final class DecoFile {
        public String deco;
        public int f, g;
    }
}
