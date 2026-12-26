package io.github.asdru22.fridium.level.area;

import io.github.asdru22.fridium.content.route.MobGroup;

import java.util.List;
import java.util.SplittableRandom;

/**
 * Picks who is in a camp.
 */
@FunctionalInterface
public interface Muster {
    /**
     * Groups of {@code count} mobs in all.
     */
    List<MobGroup> groups(int count, SplittableRandom rng);
}
