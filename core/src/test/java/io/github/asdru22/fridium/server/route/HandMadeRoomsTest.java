package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.level.Marker;
import io.github.asdru22.fridium.level.MarkerKind;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HandMadeRoomsTest {
    private static final long SEED = 7;

    private static Level map(int depth) {
        return Level.builder(1, 1).depth(depth).column(0, 0, List.of(Blocks.GRASS))
            .mark(new Marker(MarkerKind.DOOR, 0, 0, "main")).build();
    }

    @Test
    void aMapNamingADepthIsItsSpineRoom() {
        var three = map(3);
        var rooms = new HandMadeRooms(List.of(map(0), three), (room, route, seed) -> null);
        var route = Route.of(SEED, 3);
        assertSame(three, rooms.build(route.spine(), route, route.spine().seed(SEED)));
    }

    @Test
    void otherRoomsAreLeftToTheOtherBuilder() {
        var generated = map(0);
        var rooms = new HandMadeRooms(List.of(map(3)), (room, route, seed) -> generated);
        var route = Route.of(SEED, 3);
        assertSame(generated, rooms.build(route.branch(1).room(1), route, 1), "branch rooms are generated");
        var two = Route.of(SEED, 2);
        assertSame(generated, rooms.build(two.spine(), two, 1), "depths no map names are generated");
    }

    @Test
    void severalMapsOfADepthArePickedByTheRoomsSeed() {
        var a = map(1);
        var b = map(1);
        var rooms = new HandMadeRooms(List.of(a, b), (room, route, seed) -> null);
        var route = Route.of(SEED, 1);
        var seen = new java.util.HashSet<Level>();
        for (long seed = 0; seed < 20; seed++) {
            var level = rooms.build(route.spine(), route, seed);
            assertSame(level, rooms.build(route.spine(), route, seed), "the same every visit");
            seen.add(level);
        }
        assertEquals(2, seen.size());
    }
}
