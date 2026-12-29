package io.github.asdru22.fridium.content.terrain;

import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.level.area.AreaOrder;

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

    /**
     * The big area of the run {@code seed} makes of it as {@code order} asks: always the same one. Pure.
     *
     * @throws IllegalStateException if not everything ordered finds a place
     */
    Level area(AreaOrder order, long seed);
}
