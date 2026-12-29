package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.content.level.RoomPlacement;
import io.github.asdru22.fridium.content.loot.LootTable;
import io.github.asdru22.fridium.content.loot.LootTables;
import io.github.asdru22.fridium.content.route.RoomId;
import io.github.asdru22.fridium.content.route.RoomOdds;
import io.github.asdru22.fridium.content.route.RouteTuning;
import io.github.asdru22.fridium.content.route.RouteTunings;
import io.github.asdru22.fridium.content.route.ZoneDepth;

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
    AREA(null, RouteTuning::spine, zone -> LootTables.CHEST),
    /**
     * A room of a side branch.
     */
    SIDE(null, RouteTuning::branch, zone -> LootTables.CHEST),
    /**
     * The first room of a zone's last depth, where heroes heal before the boss.
     */
    CAMPFIRE(RoomPlacement.Slot.CAMPFIRE, tuning -> RouteTunings.CAMPFIRE_ROOM, zone -> LootTables.CHEST),
    /**
     * The room behind the campfire room, the last of its zone. Its chest is the prize: more, with better odds, and
     * from the second boss on more still.
     */
    BOSS(RoomPlacement.Slot.BOSS, tuning -> RouteTunings.BOSS_ROOM, zone -> zone.zone() == 1 ? LootTables.BOSS_CHEST : LootTables.GREATER_BOSS_CHEST);

    private final RoomPlacement.Slot slot;
    private final Function<RouteTuning, List<RoomOdds>> odds;
    private final Function<ZoneDepth, LootTable> chests;

    RoomKind(RoomPlacement.Slot slot, Function<RouteTuning, List<RoomOdds>> odds,
             Function<ZoneDepth, LootTable> chests) {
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
     * What a chest of such a room gives, whose depth is at {@code zone} in its zone.
     */
    LootTable chest(ZoneDepth zone) {
        return chests.apply(zone);
    }

    /**
     * What such a room may hold at a depth of {@code tuning}, with the odds of each.
     */
    List<RoomOdds> odds(RouteTuning tuning) {
        return odds.apply(tuning);
    }
}
