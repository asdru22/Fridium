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
        return weighted(room.spine() ? tuning.spine() : tuning.branch()).pick(rng).contents();
    }

    private static Weighted<Chance> weighted(RoomOdds odds) {
        return new Weighted<>(List.of(
            new Chance(Contents.NONE, odds.none()),
            new Chance(Contents.of(Content.FIGHT), odds.fight()),
            new Chance(Contents.of(Content.LOOT), odds.loot()),
            new Chance(Contents.of(Content.FIGHT, Content.LOOT), odds.both())),
            Chance::weight);
    }

    /**
     * {@code contents} with relative chance {@code weight}, at least 1.
     */
    private record Chance(Contents contents, int weight) {
    }
}
