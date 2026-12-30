package io.github.asdru22.fridium.content.level;

import io.github.asdru22.fridium.content.blocks.BlockDef;
import io.github.asdru22.fridium.content.blocks.Blocks;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Reads the tiles of maps from before blocks had shapes. A {@code castle_wall} or a {@code pillar} then closed its whole
 * tile at every height by itself; now a barrier on top does.
 */
final class OldStacks {
    /**
     * A block there is no more: {@link Blocks#WALL} that closed its tile.
     */
    private static final String CASTLE_WALL = "castle_wall";

    private OldStacks() {
    }

    /**
     * The blocks {@code ids}, as {@link LevelFormat#ids} writes them, stand for today.
     *
     * @throws IllegalArgumentException for an unknown id
     */
    static List<BlockDef> read(String ids) {
        if (ids == null) return LevelFormat.stack(null);
        var old = Arrays.asList(ids.trim().split("\\s+"));
        var stack = LevelFormat.stack(old.stream().map(id -> id.equals(CASTLE_WALL) ? Blocks.WALL.id() : id)
            .collect(Collectors.joining(" ")));
        if ((old.contains(CASTLE_WALL) || stack.contains(Blocks.PILLAR)) && !stack.contains(Blocks.BARRIER))
            stack.add(Blocks.BARRIER);
        return stack;
    }
}
