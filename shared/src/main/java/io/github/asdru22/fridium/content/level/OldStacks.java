package io.github.asdru22.fridium.content.level;

import io.github.asdru22.fridium.content.blocks.BlockState;
import io.github.asdru22.fridium.content.blocks.Blocks;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Reads the tiles of maps written with an older {@link LevelFormat#FORMAT}, as the blocks they stand for today:
 * <ul>
 * <li>Before {@link #SHAPES}, a {@code castle_wall} or a {@code pillar} closed its whole tile at every height by itself;
 * now a barrier on top does.</li>
 * <li>Before {@link #STATES}, each variant of a path or a bridge was a block of its own.</li>
 * </ul>
 */
final class OldStacks {
    /**
     * From which format on blocks have shapes, and variants.
     */
    private static final int SHAPES = 1, STATES = 2;
    /**
     * A block there is no more: {@link Blocks#WALL} that closed its tile.
     */
    private static final String CASTLE_WALL = "castle_wall";
    /**
     * A path or a bridge as a block of its own, named after its edges.
     */
    private static final Pattern VARIANT = Pattern.compile("(grass_path|bridge)_([a-z]+)");
    /**
     * What a path leading off all edges was called instead, and is now.
     */
    private static final String CROSS = "cross", ALL_EDGES = "nesw";

    private OldStacks() {
    }

    /**
     * The blocks that {@code ids}, as {@link LevelFormat#ids} wrote them in a map of {@code format}, stand for today.
     *
     * @throws IllegalArgumentException for an unknown id
     */
    static List<BlockState> read(String ids, int format) {
        if (ids == null || format >= STATES) return LevelFormat.stack(ids);
        var old = Arrays.asList(ids.trim().split("\\s+"));
        return format < SHAPES ? closed(old) : stack(old);
    }

    private static List<BlockState> stack(List<String> old) {
        return LevelFormat.stack(old.stream().map(OldStacks::state).collect(Collectors.joining(" ")));
    }

    private static String state(String old) {
        var variant = VARIANT.matcher(old);
        if (!variant.matches()) return old;
        var edges = variant.group(2);
        return variant.group(1) + "[" + (edges.equals(CROSS) ? ALL_EDGES : edges) + "]";
    }

    /**
     * {@link #stack}, with a barrier over what closed its tile by itself.
     */
    private static List<BlockState> closed(List<String> old) {
        var stack = new ArrayList<>(stack(old.stream().map(id -> id.equals(CASTLE_WALL) ? Blocks.WALL.id() : id).toList()));
        if ((old.contains(CASTLE_WALL) || stack.contains(Blocks.PILLAR.state())) && !stack.contains(Blocks.BARRIER.state()))
            stack.add(Blocks.BARRIER.state());
        return stack;
    }
}
