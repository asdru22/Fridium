package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.content.loot.LootTier;
import io.github.asdru22.fridium.content.loot.LootTiers;
import io.github.asdru22.fridium.content.route.RoomOdds;
import io.github.asdru22.fridium.content.route.RouteTuning;
import io.github.asdru22.fridium.content.route.RouteTunings;
import io.github.asdru22.fridium.content.route.ZoneDepth;
import io.github.asdru22.fridium.level.RoomPlacement;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.IntFunction;

/**
 * What a room of the run is, which decides who builds it and what it may hold.
 */
public enum RoomKind {
    /**
     * The spine room of every depth but a zone's last.
     */
    AREA(null, RouteTuning::spine, LootTiers::of),
    /**
     * A room of a side branch.
     */
    SIDE(null, RouteTuning::branch, LootTiers::of),
    /**
     * The first room of a zone's last depth, where heroes heal before the boss.
     */
    CAMPFIRE(RoomPlacement.Slot.CAMPFIRE, tuning -> RouteTunings.CAMPFIRE_ROOM, LootTiers::of),
    /**
     * The room behind the campfire room, the last of its zone. Its chest is the prize: the next tier's.
     */
    BOSS(RoomPlacement.Slot.BOSS, tuning -> RouteTunings.BOSS_ROOM, LootTiers::above);

    private final RoomPlacement.Slot slot;
    private final Function<RouteTuning, List<RoomOdds>> odds;
    private final IntFunction<LootTier> chests;

    RoomKind(RoomPlacement.Slot slot, Function<RouteTuning, List<RoomOdds>> odds,
             IntFunction<LootTier> chests) {
        this.slot = slot;
        this.odds = odds;
        this.chests = chests;
    }

    /**
     * What {@code room} is, whose depth is at {@code zone} in its zone.
     */
    public static RoomKind of(RoomId room, ZoneDepth zone) {
        if (!room.spine()) return SIDE;
        if (!zone.last()) return AREA;
        return room.boss() ? BOSS : CAMPFIRE;
    }

    /**
     * Which hand-made maps may be such a room; none for a kind that is always generated.
     */
    public Optional<RoomPlacement.Slot> slot() {
        return Optional.ofNullable(slot);
    }

    /**
     * The tier of the chests of such a room at {@code depth}, from 1.
     */
    LootTier chests(int depth) {
        return chests.apply(depth);
    }

    /**
     * What such a room may hold at a depth of {@code tuning}, with the odds of each.
     */
    List<RoomOdds> odds(RouteTuning tuning) {
        return odds.apply(tuning);
    }
}
