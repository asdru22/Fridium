package io.github.asdru22.fridium.content.route;

import io.github.asdru22.fridium.content.loot.LootTable;
import io.github.asdru22.fridium.level.SpawnPool;

import java.util.List;
import java.util.Objects;

/**
 * Builds a {@link RouteTuning}, started by {@link RouteTuning#from}. Every part must be set.
 */
final class RouteTuningBuilder {
    private final int fromDepth;
    private int minBranches;
    private int maxBranches;
    private int minLength;
    private int maxLength;
    private List<RoomOdds> spine;
    private List<RoomOdds> branch;
    private List<SpawnPool> mobs;
    private FightSize fight;
    private LootTable chest;

    RouteTuningBuilder(int fromDepth) {
        this.fromDepth = fromDepth;
    }

    /**
     * Fewest and most side branches.
     */
    RouteTuningBuilder branches(int min, int max) {
        minBranches = min;
        maxBranches = max;
        return this;
    }

    /**
     * Fewest and most rooms in a side branch.
     */
    RouteTuningBuilder lengths(int min, int max) {
        minLength = min;
        maxLength = max;
        return this;
    }

    /**
     * What a spine room may hold, with the odds of each.
     */
    RouteTuningBuilder spine(RoomOdds... odds) {
        spine = List.of(odds);
        return this;
    }

    /**
     * What a branch room may hold, with the odds of each.
     */
    RouteTuningBuilder branch(RoomOdds... odds) {
        branch = List.of(odds);
        return this;
    }

    RouteTuningBuilder mobs(List<SpawnPool> mobs) {
        this.mobs = mobs;
        return this;
    }

    RouteTuningBuilder fight(FightSize fight) {
        this.fight = fight;
        return this;
    }

    RouteTuningBuilder chest(LootTable chest) {
        this.chest = chest;
        return this;
    }

    /**
     * @throws NullPointerException     if the room odds, mobs, fight size or chest are missing
     * @throws IllegalArgumentException for counts out of range, as {@link RouteTuning} checks
     */
    RouteTuning build() {
        Objects.requireNonNull(spine, "depth " + fromDepth + ": no spine odds");
        Objects.requireNonNull(branch, "depth " + fromDepth + ": no branch odds");
        Objects.requireNonNull(mobs, "depth " + fromDepth + ": no mobs");
        Objects.requireNonNull(fight, "depth " + fromDepth + ": no fight size");
        Objects.requireNonNull(chest, "depth " + fromDepth + ": no chest");
        return new RouteTuning(fromDepth, minBranches, maxBranches, minLength, maxLength, spine, branch, mobs, fight,
            chest);
    }
}
