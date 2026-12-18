package io.github.asdru22.fridium.content.route;

import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.loot.LootTables;
import io.github.asdru22.fridium.level.SpawnPool;


import java.util.List;

import static io.github.asdru22.fridium.content.route.ContentKind.FIGHT;
import static io.github.asdru22.fridium.content.route.ContentKind.LOOT;

/**
 * Every route tuning in the game, one constant each, in order of {@link RouteTuning#fromDepth}. The first starts at
 * depth 1; each depth uses the last one starting at or before it.
 */
public final class RouteTunings {
    private static final List<SpawnPool> ORCS =
        List.of(new SpawnPool("orcs", List.of(new SpawnPool.Entry(Enemies.ORC, 1))));

    private static final FightSize FIGHTS = new FightSize(2, 3, 2, 8);

    public static final RouteTuning EARLY = new RouteTuning(1, 1, 2, 1, 2,
        List.of(RoomOdds.of(1), RoomOdds.of(6, FIGHT),
            RoomOdds.of(1, LOOT), RoomOdds.of(2, FIGHT, LOOT)),
        List.of(RoomOdds.of(1), RoomOdds.of(3, FIGHT),
            RoomOdds.of(2, LOOT), RoomOdds.of(3, FIGHT, LOOT)),
        ORCS, FIGHTS, LootTables.CHEST);

    public static final RouteTuning MIDDLE = new RouteTuning(3, 1, 3, 1, 3,
        List.of(RoomOdds.of(2), RoomOdds.of(5, FIGHT),
            RoomOdds.of(1, LOOT), RoomOdds.of(2, FIGHT, LOOT)),
        List.of(RoomOdds.of(1), RoomOdds.of(3, FIGHT),
            RoomOdds.of(2, LOOT), RoomOdds.of(3, FIGHT, LOOT)),
        ORCS, FIGHTS, LootTables.CHEST);

    public static final RouteTuning DEEP = new RouteTuning(6, 2, 3, 2, 3,
        List.of(RoomOdds.of(1), RoomOdds.of(4, FIGHT),
            RoomOdds.of(1, LOOT), RoomOdds.of(3, FIGHT, LOOT)),
        List.of(RoomOdds.of(1), RoomOdds.of(2, FIGHT),
            RoomOdds.of(2, LOOT), RoomOdds.of(4, FIGHT, LOOT)),
        ORCS, FIGHTS, LootTables.CHEST);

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
