package io.github.asdru22.fridium.random;

import java.util.SplittableRandom;

/**
 * Derives seeds from a seed, so one saved number decides many rolls, each on its own: a roll stays the same whatever
 * order the others are made in, or whether they are made at all.
 */
public final class Seeds {
    private Seeds() {
    }

    /**
     * The seed of the part of {@code seed} called {@code name} (may be null), such as one map of a game.
     */
    public static long of(long seed, String name) {
        return mix(seed, name == null ? 0 : name.hashCode());
    }

    /**
     * The seed of part {@code part} of the part of {@code seed} called {@code name}, such as the route of one depth.
     */
    public static long of(long seed, String name, int part) {
        return mix(of(seed, name), part);
    }

    /**
     * The seed of tile ({@code f}, {@code g}) under {@code seed}.
     */
    public static long of(long seed, int f, int g) {
        return mix(mix(seed, f), g);
    }

    /**
     * The seed of the room at {@code depth}, {@code branch} (0 = the spine) and {@code index} (its place in the branch,
     * 0 = the spine room) under {@code seed}: the same room is built the same way on every visit.
     */
    public static long of(long seed, int depth, int branch, int index) {
        return mix(mix(mix(seed, depth), branch), index);
    }

    private static long mix(long seed, long part) {
        return new SplittableRandom(seed ^ new SplittableRandom(part).nextLong()).nextLong();
    }
}
