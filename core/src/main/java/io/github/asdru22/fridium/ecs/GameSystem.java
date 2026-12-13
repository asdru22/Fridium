package io.github.asdru22.fridium.ecs;

/**
 * Runs once per frame, in the order it was added to the {@link World}.
 */
public interface GameSystem {
    void update(World world, float delta);
}
