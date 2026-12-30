package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.LevelFormat;
import io.github.asdru22.fridium.content.level.Marker;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.content.loot.LootTables;
import io.github.asdru22.fridium.content.route.RoomId;
import io.github.asdru22.fridium.content.route.Zones;
import io.github.asdru22.fridium.level.Pillars;
import io.github.asdru22.fridium.level.RoomTemplate;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.LongStream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Every room of the first twenty depths of many runs, as the game builds them: with the maps it ships with, and with
 * none, when a generated room stands in for each.
 */
class WholeRunTest {
    private static final int DEPTHS = 20, SEEDS = 16;
    private static final Map<String, RoomTemplate> SHIPPED = Depths.maps();

    @Test
    void theGameShipsOneMapForEachSpecialRoom() {
        assertEquals(Set.of("campfire", "boss"), SHIPPED.keySet());
        SHIPPED.forEach((name, map) -> assertEquals(name, map.placement().slot().id));
    }

    @Test
    void everyRoomIsBuiltAndEachExitLeadsWhereTheRouteSays() {
        LongStream.range(0, SEEDS).parallel().forEach(seed -> {
            play(seed, RoomCatalog.ofRun(SHIPPED), true);
            play(seed, RoomCatalog.ofRun(Map.of()), false);
        });
    }

    /**
     * Goes down the run of {@code seed} by its exits alone, building every room; {@code maps} says whether the special
     * rooms must be the shipped maps.
     */
    private static void play(long seed, RoomCatalog rooms, boolean maps) {
        var campfires = new HashSet<Integer>();
        var bosses = new HashSet<Integer>();
        RoomId from = null, at = RoomId.spine(1);
        while (at.depth() <= DEPTHS) {
            var route = Route.of(seed, at.depth());
            var zone = Zones.of(seed, at.depth());
            assertTrue(route.has(at), at + " of seed " + seed);
            RoomId on = null;
            assertEquals(new Exit(Exit.Way.ENTRANCE, from), route.exits(at).getFirst(), "where the party came from");
            for (var exit : route.exits(at)) {
                if (exit.way() == Exit.Way.ENTRANCE) continue;
                if (!at.behind(exit.to())) {
                    built(exit.to(), route, seed, rooms, false);
                    assertTrue(route.exits(exit.to()).stream().anyMatch(new Exit(Exit.Way.BACK, at)::equals));
                    continue;
                }
                assertNull(on, "one way on from " + at);
                on = exit.to();
            }
            built(at, route, seed, rooms, maps);
            var kind = RoomKind.of(at, zone);
            if (kind == RoomKind.CAMPFIRE) assertTrue(campfires.add(zone.zone()), "one campfire room a zone");
            if (kind == RoomKind.BOSS) {
                assertTrue(bosses.add(zone.zone()), "one boss's room a zone");
                assertEquals(RoomId.spine(at.depth()), from, "through the campfire room");
            }
            if (zone.last()) assertTrue(kind == RoomKind.CAMPFIRE || kind == RoomKind.BOSS, at + " is " + kind);
            from = at;
            at = on;
        }
        assertEquals(campfires, bosses);
        int zones = Zones.of(seed, DEPTHS).zone() - (Zones.of(seed, DEPTHS).last() ? 0 : 1);
        assertEquals(zones, bosses.size(), "every zone finished by depth " + DEPTHS + " of seed " + seed);
    }

    private static void built(RoomId room, Route route, long seed, RoomCatalog rooms, boolean maps) {
        var request = RoomRequest.of(room, route, seed);
        var built = rooms.build(request, null);
        var level = built.level();
        var name = room + " of seed " + seed;
        assertTrue(RoomFit.misfit(request, level).isEmpty(), name);
        var slot = request.kind().slot();
        assertEquals(slot.isPresent() && maps, built.pin().startsWith("map:"), name + " is " + built.pin());
        if (slot.isPresent() && maps) assertTrue(built.pin().startsWith("map:" + slot.get().id + "#"), built.pin());

        var plan = DoorPlan.of(route.exits(room), level.markers(MarkerKind.DOOR));
        for (var exit : route.exits(room)) {
            var doors = plan.entrySet().stream().filter(door -> door.getValue().equals(exit)).toList();
            assertEquals(1, doors.size(), exit + " of " + name);
            assertEquals(exit.name(), doors.getFirst().getKey().ref(), name);
        }
        assertEquals(route.exits(room).size(), level.markers(MarkerKind.DOOR).size(), "no door leads nowhere: " + name);
        var again = rooms.build(request, built.pin());
        assertEquals(built.pin(), again.pin());
        assertEquals(LevelFormat.writeCompact(level), LevelFormat.writeCompact(again.level()), "after a reload: " + name);
        special(request, level, name);
    }

    /**
     * What the rooms of a zone's last depth hold, on a map or generated.
     */
    private static void special(RoomRequest request, Level level, String name) {
        if (request.kind() == RoomKind.CAMPFIRE) {
            assertEquals(1, level.markers(MarkerKind.CAMPFIRE).size(), name);
            assertTrue(level.markers(MarkerKind.MOB).isEmpty() && level.markers(MarkerKind.CHEST).isEmpty(), name);
            assertTrue(Content.MERCHANT.in(level), "no merchant in " + name);
            assertTrue(Content.BLACKSMITH.in(level), "no blacksmith in " + name);
        } else assertTrue(level.markers(MarkerKind.CAMPFIRE).isEmpty(), name);
        if (request.kind() != RoomKind.BOSS) return;
        assertTrue(Content.DRUID.in(level), "no Druid in " + name);
        var mobs = level.markers(MarkerKind.MOB);
        assertEquals(1, mobs.size(), name);
        assertEquals(request.zone().boss(), level.pool(mobs.getFirst().ref()).entries().getFirst().enemy(), name);
        assertEquals(4, Pillars.standing(level).size(), name);
        assertEquals(1, level.markers(MarkerKind.CHEST).size(), name);
        for (Marker chest : level.markers(MarkerKind.CHEST))
            assertEquals(LootTables.id(request.zone().zone() == 1 ? LootTables.BOSS_CHEST : LootTables.GREATER_BOSS_CHEST), chest.ref(), name);
    }
}
