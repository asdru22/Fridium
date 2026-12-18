package io.github.asdru22.fridium.content.route;

/**
 * How a depth's route is shaped and filled, from {@code fromDepth} on (until the next tuning starts): how many side
 * branches it has, how many rooms each has, and the odds of what a spine room and a branch room holds.
 *
 * @param fromDepth   the first depth this tuning applies to, from 1
 * @param minBranches fewest side branches, at least 1
 * @param maxBranches most side branches, at least {@code minBranches}
 * @param minLength   fewest rooms in a side branch, at least 1
 * @param maxLength   most rooms in a side branch, at least {@code minLength}
 * @param spine       what a spine room holds
 * @param branch      what a branch room holds
 */
public record RouteTuning(int fromDepth, int minBranches, int maxBranches, int minLength, int maxLength,
                          RoomOdds spine, RoomOdds branch) {
    public RouteTuning {
        if (fromDepth < 1) throw new IllegalArgumentException("depth from " + fromDepth);
        if (minBranches < 1 || maxBranches < minBranches)
            throw new IllegalArgumentException("branches " + minBranches + ".." + maxBranches);
        if (minLength < 1 || maxLength < minLength)
            throw new IllegalArgumentException("lengths " + minLength + ".." + maxLength);
    }
}
