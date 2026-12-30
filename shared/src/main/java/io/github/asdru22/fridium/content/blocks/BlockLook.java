package io.github.asdru22.fridium.content.blocks;

import io.github.asdru22.fridium.sprites.SpriteRef;

import java.util.List;

/**
 * What a block is drawn as, which may change as the match goes on, by itself and everywhere at once. It is worked out
 * from the server's tick alone, so nothing is sent for it: the server knows what players see, and players see what the
 * server means.
 */
public interface BlockLook {
    /**
     * All it is ever drawn as. The first is what shows where no match runs, such as in creative mode.
     */
    List<SpriteRef> pictures();

    /**
     * Which of the {@link #pictures} it is drawn as in server tick {@code tick}.
     */
    int shown(int tick);

    /**
     * Always {@code sprite}.
     */
    static BlockLook still(SpriteRef sprite) {
        return new BlockLook() {
            @Override
            public List<SpriteRef> pictures() {
                return List.of(sprite);
            }

            @Override
            public int shown(int tick) {
                return 0;
            }
        };
    }
}
