package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.content.route.RoomOdds;
import io.github.asdru22.fridium.content.route.RouteTuning;
import io.github.asdru22.fridium.content.route.RouteTunings;
import io.github.asdru22.fridium.content.route.ZoneDepth;
import io.github.asdru22.fridium.level.RoomPlacement;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * What a room of the run is, which decides who builds it and what it may hold.
 */
public enum RoomKind {
    /**
     * The spine room of every depth but a zone's last.
     */
    AREA(null, RouteTuning::spine),
    /**
     * A room of a side branch.
     */
    SIDE(null, RouteTuning::branch),
    /**
     * The first room of a zone's last depth, where heroes heal before the boss.
     */
    CAMPFIRE(RoomPlacement.Slot.CAMPFIRE, tuning -> RouteTunings.CAMPFIRE_ROOM),
    /**
     * The room behind the campfire room, the last of its zone.
     */
    BOSS(RoomPlacement.Slot.BOSS, tuning -> RouteTunings.BOSS_ROOM);

    private final RoomPlacement.Slot slot;
    private final Function<RouteTuning, List<RoomOdds>> odds;

    RoomKind(RoomPlacement.Slot slot, Function<RouteTuning, List<RoomOdds>> odds) {
        this.slot = slot;
        this.odds = odds;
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
     * What such a room may hold at a depth of {@code tuning}, with the odds of each.
     */
    List<RoomOdds> odds(RouteTuning tuning) {
        return odds.apply(tuning);
    }
}
