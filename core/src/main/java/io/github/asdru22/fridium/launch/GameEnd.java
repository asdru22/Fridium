package io.github.asdru22.fridium.launch;

/**
 * Where a game goes when it ends, handed to its {@link io.github.asdru22.fridium.screens.GameScreen}: to the launch
 * mode's menu, or back to the editor it was played from. The screen leaves on "leave game" in its options or a lost server; the end may add a
 * key of its own.
 */
public interface GameEnd {
    /**
     * Leaves the game, saying why if {@code message} is not null.
     */
    void leave(String message);

    /**
     * Whether the player asked to leave this frame by a key of this end's own, besides the options.
     */
    default boolean asked() {
        return false;
    }
}
