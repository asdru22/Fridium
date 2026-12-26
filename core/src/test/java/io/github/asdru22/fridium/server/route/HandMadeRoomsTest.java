package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.level.Marker;
import io.github.asdru22.fridium.level.MarkerKind;
import io.github.asdru22.fridium.level.RoomPlacement;
import io.github.asdru22.fridium.level.RoomTemplate;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class HandMadeRoomsTest {
    private static final long SEED = 7;

    /**
     * A map that fits the spine room of {@code route}: a door per exit that opens, named for it,
     * a mob for a fight, a chest for loot and whoever stands there; {@code width} tiles wide, so two such maps differ.
     */
    static Level fitting(Route route, int width) {
        var room = route.spine();
        var exits = route.exits(room).stream().filter(e -> e.way().opens).toList();
        var b = Level.builder(width + exits.size() + 2, 1);
        for (int f = 0; f < width + exits.size() + 2; f++) b.column(f, 0, List.of(Blocks.GRASS));
        for (int i = 0; i < exits.size(); i++) b.mark(new Marker(MarkerKind.DOOR, i, 0, exits.get(i).name()));
        var contents = route.contents(room);
        if (contents.has(Content.FIGHT)) b.pool(Level.parse("O").pool(Level.PARSED_POOL))
            .mark(new Marker(MarkerKind.MOB, exits.size(), 0, Level.PARSED_POOL));
        if (contents.has(Content.LOOT)) b.mark(new Marker(MarkerKind.CHEST, exits.size() + 1, 0));
        int free = exits.size() + 2;
        for (var npc : contents.npcs()) b.mark(new Marker(MarkerKind.NPC, free++, 0, npc.id()));
        return b.build();
    }

    private static RoomTemplate spineAt(int depth, Level level) {
        return new RoomTemplate(level, new RoomPlacement(RoomPlacement.Slot.SPINE, depth, depth, 1));
    }

    private static RoomRequest spine(Route route) {
        return RoomRequest.of(route.spine(), route, SEED);
    }

    @Test
    void aMapPlacedAtADepthAndFittingItIsItsSpineRoom() {
        var route = Route.of(SEED, 3);
        var three = fitting(route, 4);
        var rooms = new HandMadeRooms(Map.of("other", spineAt(4, fitting(route, 5)), "three", spineAt(3, three)));
        var built = rooms.answer(spine(route)).orElseThrow();
        assertSame(three, built.level());
        assertTrue(built.pin().startsWith("map:three#"), built.pin());
    }

    @Test
    void otherRoomsAndMapsThatDoNotFitAreLeftToOtherSources() {
        var route = Route.of(SEED, 3);
        var rooms = new HandMadeRooms(Map.of("three", spineAt(3, fitting(route, 4))));
        assertTrue(rooms.answer(RoomRequest.of(route.branch(1).room(1), route, SEED)).isEmpty(), "branch rooms");
        assertTrue(rooms.answer(spine(Route.of(SEED, 2))).isEmpty(), "depths no map may go");
        var bare = Level.builder(1, 1).column(0, 0, List.of(Blocks.GRASS))
            .mark(new Marker(MarkerKind.DOOR, 0, 0, "main")).build();
        assertTrue(new HandMadeRooms(Map.of("bare", spineAt(3, bare))).answer(spine(route)).isEmpty(),
            "too few doors");
    }

    @Test
    void aPlacementAllowsItsSlotAndDepthRange() {
        var ranged = new RoomPlacement(RoomPlacement.Slot.BRANCH, 2, 4, 1);
        assertFalse(ranged.allows(1, false));
        assertTrue(ranged.allows(2, false));
        assertTrue(ranged.allows(4, false));
        assertFalse(ranged.allows(5, false));
        assertFalse(ranged.allows(3, true));
        var any = new RoomPlacement(RoomPlacement.Slot.ANY, 2, RoomPlacement.NO_LIMIT, 1);
        assertTrue(any.allows(99, true));
        assertTrue(any.allows(99, false));
    }

    @Test
    void aBranchMapIsABranchRoom() {
        var route = Route.of(SEED, 1);
        var request = RoomRequest.of(route.branch(1).room(1), route, SEED);
        var level = new GeneratedRooms().level(request);
        var rooms = new HandMadeRooms(Map.of("side", new RoomTemplate(level,
            new RoomPlacement(RoomPlacement.Slot.BRANCH, 1, RoomPlacement.NO_LIMIT, 1))));
        assertSame(level, rooms.answer(request).orElseThrow().level());
        assertTrue(rooms.answer(spine(route)).isEmpty());
    }

    @Test
    void severalFittingMapsArePickedByWeightFromTheRoomsSeed() {
        var route = Route.of(SEED, 1);
        var maps = new LinkedHashMap<String, RoomTemplate>();
        var rare = fitting(route, 4);
        maps.put("a", spineAt(1, rare));
        maps.put("b", new RoomTemplate(fitting(route, 5), new RoomPlacement(RoomPlacement.Slot.SPINE, 1, 1, 9)));
        var rooms = new HandMadeRooms(maps);
        int rarely = 0;
        for (long seed = 0; seed < 200; seed++) {
            var request = new RoomRequest(route.spine(), route.exits(route.spine()), route.contents(route.spine()),
                spine(route).zone(), seed);
            var level = rooms.answer(request).orElseThrow().level();
            assertSame(level, rooms.answer(request).orElseThrow().level(), "the same every visit");
            if (level == rare) rarely++;
        }
        assertTrue(rarely > 0 && rarely < 60, "weight 1 against 9: " + rarely);
    }

    @Test
    void aPinnedMapIsRebuiltWhateverMapsCameSinceButNotOnceChanged() {
        var route = Route.of(SEED, 1);
        var a = fitting(route, 4);
        var pin = new HandMadeRooms(Map.of("a", spineAt(1, a))).answer(spine(route)).orElseThrow().pin();

        var more = new LinkedHashMap<String, RoomTemplate>();
        for (int i = 0; i < 5; i++) more.put("new" + i, spineAt(1, fitting(route, 5 + i)));
        more.put("a", spineAt(2, a));
        assertSame(a, new HandMadeRooms(more).rebuild(spine(route), pin).orElseThrow().level(),
            "even once placed elsewhere");

        var changed = new HandMadeRooms(Map.of("a", spineAt(1, fitting(route, 9))));
        assertTrue(changed.rebuild(spine(route), pin).isEmpty(), "the map changed");
        assertTrue(new HandMadeRooms(Map.of()).rebuild(spine(route), pin).isEmpty(), "the map is gone");
        assertTrue(changed.rebuild(spine(route), GeneratedRooms.PIN).isEmpty(), "not its pin");
    }
}
