package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.random.Weighted;

import java.util.List;
import java.util.SplittableRandom;

/**
 * How likely a room is to hold each {@link Contents}: spine rooms mostly fight, as the main way is where the run's
 * mobs are; branch rooms more often hold loot, worth the walk off the spine. The same at every depth for now; plan
 * step 10 moves the odds to content data, by depth.
 */
public final class ContentOdds {
    private static final Weighted<Odds> SPINE = new Weighted<>(List.of(
        new Odds(Contents.NONE, 1),
        new Odds(Contents.of(Content.FIGHT), 6),
        new Odds(Contents.of(Content.LOOT), 1),
        new Odds(Contents.of(Content.FIGHT, Content.LOOT), 2)), Odds::weight);
    private static final Weighted<Odds> BRANCH = new Weighted<>(List.of(
        new Odds(Contents.NONE, 1),
        new Odds(Contents.of(Content.FIGHT), 3),
        new Odds(Contents.of(Content.LOOT), 2),
        new Odds(Contents.of(Content.FIGHT, Content.LOOT), 3)), Odds::weight);

    private ContentOdds() {
    }

    /**
     * What {@code room} holds, rolled from {@code rng}.
     */
    public static Contents roll(RoomId room, SplittableRandom rng) {
        return (room.spine() ? SPINE : BRANCH).pick(rng).contents();
    }

    /**
     * {@code contents} with relative chance {@code weight}, at least 1.
     */
    private record Odds(Contents contents, int weight) {
    }
}
