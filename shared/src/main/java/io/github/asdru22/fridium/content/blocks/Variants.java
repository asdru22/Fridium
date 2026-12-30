package io.github.asdru22.fridium.content.blocks;

import java.util.List;

/**
 * The variants a kind of block comes in, by name: which there are, how each looks from another side, and which of them
 * goes with what is around it. One class per way of varying, such as {@link Edges}; a new block picks one.
 */
public interface Variants {
    /**
     * Of a block that is always the same: one variant without a name.
     */
    Variants NONE = () -> List.of("");

    /**
     * Every variant, the one put down unless something else is asked for first.
     */
    List<String> names();

    /**
     * What {@code name} is drawn as once the view turns one quarter turn counterclockwise.
     */
    default String turned(String name) {
        return name;
    }

    /**
     * The {@link Edge edges} of its tile that {@code name} leads off by, a {@link Edge#bit} each.
     */
    default int edges(String name) {
        return 0;
    }

    /**
     * Whether a block of this kind turns into what goes with its neighbours, in creative mode.
     */
    default boolean joins() {
        return false;
    }

    /**
     * What {@code name} becomes when a block to join is across each of {@code edges}: itself unless it {@link #joins}.
     */
    default String fitting(String name, int edges) {
        return name;
    }

    /**
     * What the file of {@code name}'s sprite calls it.
     */
    default String sprite(String name) {
        return name;
    }
}
