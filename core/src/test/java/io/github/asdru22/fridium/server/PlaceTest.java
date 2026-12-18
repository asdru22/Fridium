package io.github.asdru22.fridium.server;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.level.MarkerKind;
import io.github.asdru22.fridium.entities.DoorLook;
import io.github.asdru22.fridium.server.route.Exit;
import io.github.asdru22.fridium.server.route.GeneratedRooms;
import io.github.asdru22.fridium.server.route.RoomId;
import io.github.asdru22.fridium.server.route.Route;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PlaceTest {
    private static final Route ROUTE = Route.of(7, 2);

    private static Place room(RoomId room) {
        return Place.room(room, new GeneratedRooms().build(room, ROUTE, room.seed(7)), ROUTE);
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
    void withNoDoorBackADoorStillDecides() {
        var spine = room(ROUTE.spine());
        assertEquals(spine.level().arrivals(), spine.arrivals(null), "from the lobby");
        assertEquals(spine.level().arrivals(), spine.arrivals(RoomId.spine(1)), "from the depth above");
    }

    @Test
    void theMainExitIsAGateAndOtherDoorsAreWooden() {
        for (var room : ROUTE.rooms())
            for (var exit : room(room).doors().values())
                assertEquals(exit.way() == Exit.Way.MAIN ? DoorLook.GATE : DoorLook.WOODEN, exit.way().look,
                    room + " " + exit.name());
    }

    @Test
    void onlyAFirstBranchDoorSaysWhatItsRoomHolds() {
        var spine = room(ROUTE.spine());
        for (var exit : spine.doors().values())
            if (exit.way() == Exit.Way.BRANCH) assertEquals(ROUTE.contents(exit.to()), spine.holds(exit));
            else assertNull(spine.holds(exit), exit.name());
    }

    @Test
    void everyDoorOfTheFirstLevelLeadsIntoTheRun() {
        var level = Level.parse("D.D");
        var place = Place.start("lobby", level, RoomId.spine(3));
        assertNull(place.room());
        assertEquals(level.markers(MarkerKind.DOOR), List.copyOf(place.doors().keySet()));
        assertTrue(place.doors().values().stream().allMatch(e -> e.to().equals(RoomId.spine(3))));
    }
}
