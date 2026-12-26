package io.github.asdru22.fridium.level;

import io.github.asdru22.fridium.content.blocks.BlockDef;
import io.github.asdru22.fridium.content.decos.DecoDef;
import io.github.asdru22.fridium.content.decos.Decos;
import io.github.asdru22.fridium.net.Protocol;

import java.util.List;

/**
 * Tile (f, g) of a level in play becomes a stack of {@code blocks} under {@code deco}, whatever it was: a stone pillar
 * becomes the floor it stood on. It says all of the tile, not the difference, so what a level looks like never depends
 * on how often or in which order the changes of other tiles came. The server, its clients and a room rebuilt from the
 * save all make it with {@link io.github.asdru22.fridium.Level#change}. Blocks and decoration travel and are saved by
 * id, as {@link LevelFormat} writes them.
 *
 * @param blocks bottom first; none for a hole
 * @param deco   null for none
 */
public record TileChange(int f, int g, List<BlockDef> blocks, DecoDef deco) {
    public TileChange {
        blocks = List.copyOf(blocks);
    }

    /**
     * The change that {@code blocks}, ids bottom first separated by spaces, and {@code deco}, an id or null, name.
     *
     * @throws IllegalArgumentException for an unknown id
     */
    public static TileChange of(int f, int g, String blocks, String deco) {
        return new TileChange(f, g, LevelFormat.stack(blocks), deco == null ? null : Decos.byId(deco));
    }

    /**
     * What the host said in {@code message}.
     *
     * @throws IllegalArgumentException for an unknown id
     */
    public static TileChange of(Protocol.TileChanged message) {
        return of(message.f, message.g, message.blocks, message.deco);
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
        message.deco = decoId();
        return message;
    }

    /**
     * Ids of {@link #blocks}, separated by spaces; "" for a hole.
     */
    public String blockIds() {
        return LevelFormat.ids(blocks);
    }

    /**
     * Id of {@link #deco}, null for none.
     */
    public String decoId() {
        return deco == null ? null : deco.id();
    }
}
