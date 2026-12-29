package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.content.route.RoomOdds;
import io.github.asdru22.fridium.content.route.RouteTuning;
import io.github.asdru22.fridium.random.Weighted;

import java.util.SplittableRandom;

/**
 * How likely a room is to hold each {@link Contents}, from the depth's {@link RouteTuning} and what the room is
 * ({@link RoomKind}): spine and branch odds differ, and a campfire or boss's room always holds the same.
 */
public final class ContentOdds {
    private ContentOdds() {
    }

    /**
     * What a room of {@code kind} holds, rolled from {@code rng} with the odds of {@code tuning} for it.
     */
    public static Contents roll(RoomKind kind, RouteTuning tuning, SplittableRandom rng) {
        var odds = new Weighted<>(kind.odds(tuning), RoomOdds::weight);
        return new Contents(odds.pick(rng).holds().stream().map(Content::of).toList());
    }
}
