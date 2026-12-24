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
        List.of(new SpawnPool("orcs", List.of(new SpawnPool.Entry(Enemies.ORC, 1),
            new SpawnPool.Entry(Enemies.ORC_LANCER, 1), new SpawnPool.Entry(Enemies.ORC_BRUTE, 1),
            new SpawnPool.Entry(Enemies.ORC_SCOUT, 1))));

    private static final FightSize FIGHTS = new FightSize(2, 3, 2, 8);

    public static final RouteTuning EARLY = RouteTuning.from(1)
        .branches(1, 2)
        .lengths(1, 2)
        .spine(RoomOdds.of(1), RoomOdds.of(6, FIGHT),
            RoomOdds.of(1, LOOT), RoomOdds.of(2, FIGHT, LOOT))
        .branch(RoomOdds.of(1), RoomOdds.of(3, FIGHT),
            RoomOdds.of(2, LOOT), RoomOdds.of(3, FIGHT, LOOT))
        .mobs(ORCS)
        .fight(FIGHTS)
        .chest(LootTables.CHEST)
        .build();

    public static final RouteTuning MIDDLE = RouteTuning.from(3)
        .branches(1, 3)
        .lengths(1, 3)
        .spine(RoomOdds.of(2), RoomOdds.of(5, FIGHT),
            RoomOdds.of(1, LOOT), RoomOdds.of(2, FIGHT, LOOT))
        .branch(RoomOdds.of(1), RoomOdds.of(3, FIGHT),
            RoomOdds.of(2, LOOT), RoomOdds.of(3, FIGHT, LOOT))
        .mobs(ORCS)
        .fight(FIGHTS)
        .chest(LootTables.CHEST)
        .build();

    public static final RouteTuning DEEP = RouteTuning.from(6)
        .branches(2, 3)
        .lengths(2, 3)
        .spine(RoomOdds.of(1), RoomOdds.of(4, FIGHT),
            RoomOdds.of(1, LOOT), RoomOdds.of(3, FIGHT, LOOT))
        .branch(RoomOdds.of(1), RoomOdds.of(2, FIGHT),
            RoomOdds.of(2, LOOT), RoomOdds.of(4, FIGHT, LOOT))
        .mobs(ORCS)
        .fight(FIGHTS)
        .chest(LootTables.CHEST)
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
