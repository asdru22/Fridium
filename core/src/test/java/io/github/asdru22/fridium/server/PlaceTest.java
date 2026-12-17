package io.github.asdru22.fridium.server;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.level.MarkerKind;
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
            assertEquals(ROUTE.exits(room).stream().map(Exit::to).toList(), List.copyOf(room(room).doors().values()),
                room.toString());
    }

    @Test
    void comingBackFromABranchArrivesOnItsDoor() {
        var spine = room(ROUTE.spine());
        var branch = ROUTE.branch(1).room(1);
        var door = spine.doors().entrySet().stream().filter(e -> e.getValue().equals(branch)).findFirst().orElseThrow()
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
    void everyDoorOfTheFirstLevelLeadsIntoTheRun() {
        var level = Level.parse("D.D");
        var place = Place.start("lobby", level, RoomId.spine(3));
        assertNull(place.room());
        assertEquals(level.markers(MarkerKind.DOOR), List.copyOf(place.doors().keySet()));
        assertTrue(place.doors().values().stream().allMatch(RoomId.spine(3)::equals));
    }
}
