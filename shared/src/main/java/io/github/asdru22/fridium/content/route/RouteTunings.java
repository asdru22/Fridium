package io.github.asdru22.fridium.content.route;

import java.util.List;

import static io.github.asdru22.fridium.content.route.ContentKind.BLACKSMITH;
import static io.github.asdru22.fridium.content.route.ContentKind.BOSS;
import static io.github.asdru22.fridium.content.route.ContentKind.CAMPFIRE;
import static io.github.asdru22.fridium.content.route.ContentKind.DRUID;
import static io.github.asdru22.fridium.content.route.ContentKind.FIGHT;
import static io.github.asdru22.fridium.content.route.ContentKind.LOOT;
import static io.github.asdru22.fridium.content.route.ContentKind.MERCHANT;

/**
 * Every route tuning in the game, one constant each, in order of {@link RouteTuning#fromDepth}. The first starts at
 * depth 1; each depth uses the last one starting at or before it.
 */
public final class RouteTunings {
    /**
     * Fights of side rooms. A big area counts its own mobs ({@code content/terrain/AreaSize}).
     */
    private static final FightSize FIGHTS = new FightSize(2, 3, 2, 8);
    /**
     * What every spine room holds, as each is a big area, which has mobs and chests.
     */
    private static final RoomOdds AREA = RoomOdds.of(1, FIGHT, LOOT);
    /**
     * What the campfire room of a zone's last depth holds, whatever the depth.
     */
    public static final List<RoomOdds> CAMPFIRE_ROOM = List.of(RoomOdds.of(1, CAMPFIRE, MERCHANT, BLACKSMITH));
    /**
     * What the boss's room holds, whatever the depth.
     */
    public static final List<RoomOdds> BOSS_ROOM = List.of(RoomOdds.of(1, BOSS, LOOT, DRUID));

    public static final RouteTuning EARLY = RouteTuning.from(1)
        .branches(1, 2)
        .lengths(1, 1)
        .spine(AREA)
        .branch(RoomOdds.of(1), RoomOdds.of(3, FIGHT),
            RoomOdds.of(2, LOOT), RoomOdds.of(3, FIGHT, LOOT))
        .fight(FIGHTS)
        .build();

    public static final RouteTuning MIDDLE = RouteTuning.from(3)
        .branches(1, 3)
        .lengths(1, 1)
        .spine(AREA)
        .branch(RoomOdds.of(1), RoomOdds.of(3, FIGHT),
            RoomOdds.of(2, LOOT), RoomOdds.of(3, FIGHT, LOOT))
        .fight(FIGHTS)
        .build();

    public static final RouteTuning DEEP = RouteTuning.from(6)
        .branches(2, 3)
        .lengths(1, 1)
        .spine(AREA)
        .branch(RoomOdds.of(1), RoomOdds.of(2, FIGHT),
            RoomOdds.of(2, LOOT), RoomOdds.of(4, FIGHT, LOOT))
        .fight(FIGHTS)
        .build();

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
