package io.github.asdru22.fridium.content.level;

import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.SerializationException;
import io.github.asdru22.fridium.content.blocks.BlockDef;
import io.github.asdru22.fridium.content.blocks.BlockState;
import io.github.asdru22.fridium.content.blocks.Blocks;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * What grew on the tiles of a map written before {@link #BLOCKS}, when bushes and the like were no blocks: a second
 * grid, {@code decoRows}, laid out as {@code rows}, each cell an index in the palette {@code decos}, "" for nothing.
 * Either may be missing or null, for a map where nothing grows.
 */
final class OldDecos {
    /**
     * From which {@link LevelFormat#FORMAT} on they are blocks on top of their stack.
     */
    private static final int BLOCKS = 3;
    /**
     * The block each of them is now, by the id it had.
     */
    private static final Map<String, BlockDef> NOW = Map.of("grass", Blocks.TALL_GRASS, "shrub", Blocks.SHRUB,
        "bush", Blocks.BUSH);

    /**
     * The block that grows on each tile, by row as the file has them and f; null for none.
     */
    private final BlockDef[][] grid;

    private OldDecos(BlockDef[][] grid) {
        this.grid = grid;
    }

    /**
     * The decorations of the map {@code root}, {@code width} by {@code height} tiles, written in {@code format}.
     *
     * @throws IllegalArgumentException if they are not laid out so, or one is unknown
     */
    static OldDecos read(JsonValue root, int format, int width, int height) {
        var grid = new BlockDef[height][width];
        if (format >= BLOCKS) return new OldDecos(grid);
        String[] ids;
        LevelFormat.Row[] rows;
        try {
            ids = LevelFormat.json().readValue("decos", String[].class, root);
            rows = LevelFormat.json().readValue("decoRows", LevelFormat.Row[].class, root);
        } catch (SerializationException e) {
            throw new IllegalArgumentException("Not a level: " + e.getMessage(), e);
        }
        if (rows == null) return new OldDecos(grid);
        if (rows.length != height) throw new IllegalArgumentException("Level needs " + height + " deco rows");
        var palette = new ArrayList<BlockDef>();
        if (ids != null) for (var id : ids) palette.add(id == null || id.isBlank() ? null : now(id.trim()));
        for (int r = 0; r < height; r++) {
            var row = LevelFormat.row(rows, r, width, "Deco row");
            for (int f = 0; f < width; f++) grid[r][f] = LevelFormat.entry(palette, row[f], "deco", "Deco row " + r);
        }
        return new OldDecos(grid);
    }

    private static BlockDef now(String id) {
        var block = NOW.get(id);
        if (block == null) throw new IllegalArgumentException("Unknown deco " + id);
        return block;
    }

    /**
     * {@code stack}, the blocks of tile {@code f} of row {@code r}, under what grew there.
     */
    List<BlockState> over(List<BlockState> stack, int r, int f) {
        if (grid[r][f] == null) return stack;
        var grown = new ArrayList<>(stack);
        grown.add(grid[r][f].state());
        return grown;
    }
}
