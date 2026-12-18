package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.level.Marker;
import io.github.asdru22.fridium.level.MarkerKind;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class HandMadeRoomsTest {
    private static final long SEED = 7;

    /**
     * A map naming {@code depth} that fits the spine room of {@code route}: a door per exit that opens, named for it,
     * a mob for a fight and a chest for loot; {@code width} tiles wide, so two such maps differ.
     */
    static Level fitting(Route route, int depth, int width) {
        var room = route.spine();
        var exits = route.exits(room).stream().filter(e -> e.way().opens).toList();
        var b = Level.builder(width + exits.size() + 2, 1).depth(depth);
        for (int f = 0; f < width + exits.size() + 2; f++) b.column(f, 0, List.of(Blocks.GRASS));
        for (int i = 0; i < exits.size(); i++) b.mark(new Marker(MarkerKind.DOOR, i, 0, exits.get(i).name()));
        var contents = route.contents(room);
        if (contents.has(Content.FIGHT)) b.pool(Level.parse("O").pool(Level.PARSED_POOL))
            .mark(new Marker(MarkerKind.MOB, exits.size(), 0, Level.PARSED_POOL));
        if (contents.has(Content.LOOT)) b.mark(new Marker(MarkerKind.CHEST, exits.size() + 1, 0));
        return b.build();
    }

    private static RoomRequest spine(Route route) {
        return RoomRequest.of(route.spine(), route, SEED);
    }

    @Test
    void aMapNamingADepthAndFittingItIsItsSpineRoom() {
        var route = Route.of(SEED, 3);
        var three = fitting(route, 3, 4);
        var rooms = new HandMadeRooms(Map.of("other", fitting(route, 0, 4), "three", three));
        var built = rooms.answer(spine(route)).orElseThrow();
        assertSame(three, built.level());
        assertTrue(built.pin().startsWith("map:three#"), built.pin());
    }

    @Test
    void otherRoomsAndMapsThatDoNotFitAreLeftToOtherSources() {
        var route = Route.of(SEED, 3);
        var rooms = new HandMadeRooms(Map.of("three", fitting(route, 3, 4)));
        assertTrue(rooms.answer(RoomRequest.of(route.branch(1).room(1), route, SEED)).isEmpty(), "branch rooms");
        var two = Route.of(SEED, 2);
        assertTrue(rooms.answer(spine(two)).isEmpty(), "depths no map names");
        var bare = Level.builder(1, 1).depth(3).column(0, 0, List.of(Blocks.GRASS))
            .mark(new Marker(MarkerKind.DOOR, 0, 0, "main")).build();
        assertTrue(new HandMadeRooms(Map.of("bare", bare)).answer(spine(route)).isEmpty(), "too few doors");
    }

    @Test
    void severalMapsOfADepthArePickedByTheRoomsSeed() {
        var route = Route.of(SEED, 1);
        var maps = new LinkedHashMap<String, Level>();
        maps.put("a", fitting(route, 1, 4));
        maps.put("b", fitting(route, 1, 5));
        var rooms = new HandMadeRooms(maps);
        var seen = new HashSet<Level>();
        for (long seed = 0; seed < 20; seed++) {
            var request = new RoomRequest(route.spine(), route.exits(route.spine()), route.contents(route.spine()), seed);
            var level = rooms.answer(request).orElseThrow().level();
            assertSame(level, rooms.answer(request).orElseThrow().level(), "the same every visit");
            seen.add(level);
        }
        assertEquals(2, seen.size());
    }

    @Test
    void aPinnedMapIsRebuiltWhateverMapsCameSinceButNotOnceChanged() {
        var route = Route.of(SEED, 1);
        var a = fitting(route, 1, 4);
        var pin = new HandMadeRooms(Map.of("a", a)).answer(spine(route)).orElseThrow().pin();

        var more = new LinkedHashMap<String, Level>();
        for (int i = 0; i < 5; i++) more.put("new" + i, fitting(route, 1, 5 + i));
        more.put("a", a);
        assertSame(a, new HandMadeRooms(more).rebuild(spine(route), pin).orElseThrow().level());

        var changed = new HandMadeRooms(Map.of("a", fitting(route, 1, 9)));
        assertTrue(changed.rebuild(spine(route), pin).isEmpty(), "the map changed");
        assertTrue(new HandMadeRooms(Map.of()).rebuild(spine(route), pin).isEmpty(), "the map is gone");
        assertTrue(changed.rebuild(spine(route), GeneratedRooms.PIN).isEmpty(), "not its pin");
    }
}
