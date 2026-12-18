package io.github.asdru22.fridium.content.route;

import java.util.List;

/**
 * Every route tuning in the game, one constant each, in order of {@link RouteTuning#fromDepth}. The first starts at
 * depth 1; each depth uses the last one starting at or before it.
 */
public final class RouteTunings {
    public static final RouteTuning EARLY = new RouteTuning(1, 1, 2, 1, 2,
        new RoomOdds(1, 6, 1, 2), new RoomOdds(1, 3, 2, 3));

    public static final RouteTuning MIDDLE = new RouteTuning(3, 1, 3, 1, 3,
        new RoomOdds(2, 5, 1, 2), new RoomOdds(1, 3, 2, 3));

    public static final RouteTuning DEEP = new RouteTuning(6, 2, 3, 2, 3,
        new RoomOdds(1, 4, 1, 3), new RoomOdds(1, 2, 2, 4));

    /**
     * Every tuning, in order.
     */
    public static final List<RouteTuning> ALL = List.of(EARLY, MIDDLE, DEEP);

    /**
     * The tuning of {@code depth} (from 1): the last one starting at or before it.
     *
     * @throws IllegalArgumentException if {@code depth} is below 1
     */
    public static RouteTuning of(int depth) {
        if (depth < 1) throw new IllegalArgumentException("depth " + depth);
        RouteTuning found = null;
        for (var tuning : ALL) if (tuning.fromDepth() <= depth) found = tuning;
        return found;
    }

    private RouteTunings() {
    }
}
