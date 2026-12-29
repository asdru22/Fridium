package io.github.asdru22.fridium.server;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.content.route.RoomId;
import io.github.asdru22.fridium.entities.DoorLook;
import io.github.asdru22.fridium.server.route.Exit;
import io.github.asdru22.fridium.server.route.GeneratedRooms;
import io.github.asdru22.fridium.server.route.RoomCatalog;
import io.github.asdru22.fridium.server.route.RoomRequest;
import io.github.asdru22.fridium.server.route.Route;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class PlaceTest {
    private static final Route ROUTE = Route.of(7, 2);

    private static Place room(RoomId room) {
        return Place.room(room, new GeneratedRooms().level(RoomRequest.of(room, ROUTE, 7)), ROUTE);
    }

    @Test
    void eachRoomHasADoorPerExit() {
        for (var room : ROUTE.rooms())
            assertEquals(ROUTE.exits(room).stream().map(Exit::to).toList(), room(room).doors().values().stream().map(Exit::to).toList(),
                room.toString());
    }

    @Test
    void comingBackFromABranchArrivesOnItsDoor() {
        var spine = room(ROUTE.spine());
        var branch = ROUTE.branch(1).room(1);
        var door = spine.doors().entrySet().stream().filter(e -> e.getValue().to().equals(branch)).findFirst().orElseThrow()
            .getKey();
        var arrivals = spine.arrivals(branch);
        assertEquals(1, arrivals.size);
        assertEquals(new Vector2(door.f(), door.g()), arrivals.first());
    }

    @Test
    void arrivingInASpineRoomLandsOnItsEntranceNeverOnTheMainExit() {
        var spine = room(ROUTE.spine());
        var entrance = spine.doors().entrySet().stream().filter(e -> e.getValue().way() == Exit.Way.ENTRANCE)
            .findFirst().orElseThrow().getKey();
        var expected = new Vector2(entrance.f(), entrance.g());
        for (var from : new RoomId[]{null, RoomId.spine(1)}) {
            var arrivals = spine.arrivals(from);
            assertEquals(1, arrivals.size, "from " + from);
            assertEquals(expected, arrivals.first(), "from " + from);
        }
    }

    /**
     * As rooms are built in the run, without hand-made maps.
     */
    @Test
    void everyRoomOfTheRunIsArrivedInOnTheDoorThePartyComesBy() {
        var rooms = RoomCatalog.ofRun(Map.of());
        for (long seed = 0; seed < 6; seed++)
            for (int depth = 1; depth <= 7; depth++) {
                var route = Route.of(seed, depth);
                var place = Place.room(route.spine(), rooms.build(RoomRequest.of(route.spine(), route, seed), null).level(),
                    route);
                assertArrives(place, route.exits(route.spine()).getFirst().to(), "entrance");
                if (route.has(RoomId.boss(depth))) {
                    var boss = rooms.build(RoomRequest.of(RoomId.boss(depth), route, seed), null).level();
                    assertArrives(Place.room(RoomId.boss(depth), boss, route), route.spine(), "entrance");
                }
                for (var branch : route.branches()) {
                    assertArrives(place, branch.room(1), "branch " + branch.number());
                    var side = rooms.build(RoomRequest.of(branch.room(1), route, seed), null).level();
                    assertArrives(Place.room(branch.room(1), side, route), route.spine(), "back");
                }
            }
    }

    private static void assertArrives(Place place, RoomId from, String door) {
        var at = place.level().markers(MarkerKind.DOOR).stream().filter(d -> d.ref().equals(door)).findFirst().orElseThrow();
        assertEquals(Array.with(new Vector2(at.f(), at.g())), place.arrivals(from), place.room() + " from " + from);
    }

    @Test
    void fromABranchTheDoorBackStillWinsOverTheEntrance() {
        var spine = room(ROUTE.spine());
        var branch = ROUTE.branch(1).room(1);
        assertNotEquals(spine.arrivals(null), spine.arrivals(branch));
    }

    @Test
    void withNoEntranceADoorStillDecides() {
        var level = Level.parse("D.D");
        var place = Place.start(level, RoomId.spine(1), LevelRules.LOBBY);
        assertEquals(level.arrivals(), place.arrivals(null));
        assertEquals(level.arrivals(), place.arrivals(RoomId.spine(2)));
    }

    @Test
    void theEntranceNeverOpensAndOthersDo() {
        for (var room : ROUTE.rooms())
            for (var exit : room(room).doors().values())
                assertEquals(exit.way() != Exit.Way.ENTRANCE, exit.way().opens, room + " " + exit.name());
    }

    @Test
    void theEntranceIsAGateTheMainExitIsWoodenAndBranchDoorsAreTunnels() {
        for (var room : ROUTE.rooms())
            for (var exit : room(room).doors().values()) {
                var expected = switch (exit.way()) {
                    case ENTRANCE -> DoorLook.GATE;
                    case MAIN, ONWARD -> DoorLook.WOODEN;
                    case BRANCH, BACK, ON, SHORTCUT -> DoorLook.TUNNEL;
                };
                assertEquals(expected, exit.way().look, room + " " + exit.name());
            }
    }

    @Test
    void everyDoorOfTheFirstLevelLeadsIntoTheRun() {
        var level = Level.parse("D.D");
        var place = Place.start(level, RoomId.spine(3), LevelRules.LOBBY);
        assertNull(place.room());
        assertEquals(level.markers(MarkerKind.DOOR), List.copyOf(place.doors().keySet()));
        assertTrue(place.doors().values().stream().allMatch(e -> e.to().equals(RoomId.spine(3))));
    }
}
