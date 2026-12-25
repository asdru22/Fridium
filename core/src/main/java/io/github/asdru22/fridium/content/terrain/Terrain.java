package io.github.asdru22.fridium.content.terrain;

import io.github.asdru22.fridium.Level;

/**
 * A kind of place levels are generated of: a constant in {@link Terrains}, whose class knows how to build its levels.
 */
public interface Terrain {
    /**
     * Name it is launched by.
     */
    String id();

    /**
     * The level {@code seed} makes of it: always the same one. Pure.
     */
    Level level(long seed);
}
