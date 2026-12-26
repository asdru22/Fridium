package io.github.asdru22.fridium.content.route;

import java.util.List;

/**
 * How a depth's route is shaped and filled, from {@code fromDepth} on (until the next tuning starts): how many side
 * branches it has, how many rooms each has, the odds of what a spine room and a branch room holds, and what that is
 * made of.
 *
 * @param fromDepth   the first depth this tuning applies to, from 1
 * @param minBranches fewest side branches, at least 1
 * @param maxBranches most side branches, at least {@code minBranches}
 * @param minLength   fewest rooms in a side branch, at least 1
 * @param maxLength   most rooms in a side branch, at least {@code minLength}
 * @param spine       what a spine room that is a big area may hold, with the odds of each
 * @param branch      what a branch room may hold, with the odds of each
 * @param fight       how many mobs a fight has; which ones is up to {@link MobGroups}
 */
public record RouteTuning(int fromDepth, int minBranches, int maxBranches, int minLength, int maxLength,
                          List<RoomOdds> spine, List<RoomOdds> branch,
                          FightSize fight) {
    public RouteTuning {
        if (fromDepth < 1) throw new IllegalArgumentException("depth from " + fromDepth);
        if (minBranches < 1 || maxBranches < minBranches)
            throw new IllegalArgumentException("branches " + minBranches + ".." + maxBranches);
        if (minLength < 1 || maxLength < minLength)
            throw new IllegalArgumentException("lengths " + minLength + ".." + maxLength);
        spine = List.copyOf(spine);
        branch = List.copyOf(branch);
        if (spine.isEmpty() || branch.isEmpty()) throw new IllegalArgumentException("a room needs odds");
    }

    /**
     * Starts the tuning that applies from {@code fromDepth} on.
     */
    static RouteTuningBuilder from(int fromDepth) {
        return new RouteTuningBuilder(fromDepth);
    }
}
