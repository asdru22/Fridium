package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.content.route.RoomOdds;
import io.github.asdru22.fridium.content.route.RouteTuning;
import io.github.asdru22.fridium.random.Weighted;

import java.util.List;
import java.util.SplittableRandom;

/**
 * How likely a room is to hold each {@link Contents}, from the depth's {@link RouteTuning} (spine and branch odds
 * differ there: branch rooms more often hold loot, worth the walk off the spine).
 */
public final class ContentOdds {
    private ContentOdds() {
    }

    /**
     * What {@code room} holds, rolled from {@code rng} with the odds of {@code tuning} for its kind of room.
     */
    public static Contents roll(RoomId room, RouteTuning tuning, SplittableRandom rng) {
        var odds = new Weighted<>(room.spine() ? tuning.spine() : tuning.branch(), RoomOdds::weight);
        return new Contents(odds.pick(rng).holds().stream().map(Content::of).toList());
    }
}
