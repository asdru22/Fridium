package io.github.asdru22.fridium.content.level;

import io.github.asdru22.fridium.content.blocks.BlockState;
import io.github.asdru22.fridium.net.Protocol;

import java.util.List;

/**
 * Tile (f, g) of a level in play becomes a stack of {@code blocks}, whatever it was: a stone pillar
 * becomes the floor it stood on. It says all of the tile, not the difference, so what a level looks like never depends
 * on how often or in which order the changes of other tiles came. The server, its clients and a room rebuilt from the
 * save all make it with {@link Level#change}. Blocks travel and are saved by id, as
 * {@link LevelFormat} writes them.
 *
 * @param blocks bottom first; none for a hole
 */
public record TileChange(int f, int g, List<BlockState> blocks) {
    public TileChange {
        blocks = List.copyOf(blocks);
    }

    /**
     * The change that {@code blocks}, ids bottom first separated by spaces, name.
     *
     * @throws IllegalArgumentException for an unknown id
     */
    public static TileChange of(int f, int g, String blocks) {
        return new TileChange(f, g, LevelFormat.stack(blocks));
    }

    /**
     * What the host said in {@code message}.
     *
     * @throws IllegalArgumentException for an unknown id
     */
    public static TileChange of(Protocol.TileChanged message) {
        return of(message.f, message.g, message.blocks);
    }

    /**
     * The message that tells clients of it, made on server tick {@code tick}.
     */
    public Protocol.TileChanged toMessage(int tick) {
        var message = new Protocol.TileChanged();
        message.tick = tick;
        message.f = f;
        message.g = g;
        message.blocks = blockIds();
        return message;
    }

    /**
     * Ids of {@link #blocks}, separated by spaces; "" for a hole.
     */
    public String blockIds() {
        return LevelFormat.ids(blocks);
    }
}
