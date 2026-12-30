package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.Marker;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.content.level.PlacedProp;
import io.github.asdru22.fridium.content.level.RoomPlacement;
import io.github.asdru22.fridium.content.props.Props;
import io.github.asdru22.fridium.content.route.RoomId;
import io.github.asdru22.fridium.level.RoomTemplate;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class HandMadeRoomsTest {
    private static final long SEED = 7;
    /**
     * The depth with the campfire room, the only spine room hand-made maps are for.
     */
    private static final int LAST = Depths.last(SEED);
    private static final Route ROUTE = Route.of(SEED, LAST);

    /**
     * A map that fits the spine room of {@code route}: a door per exit that opens, named for it,
     * a mob for a fight, a chest for loot, a campfire for rest and whoever stands there; {@code width} tiles wide, so
     * two such maps differ.
     */
    static Level fitting(Route route, int width) {
        var room = route.spine();
        var exits = route.exits(room).stream().filter(e -> e.way().opens).toList();
        var b = Level.builder(width + exits.size() + 2, 1);
        for (int f = 0; f < width + exits.size() + 2; f++) b.column(f, 0, Blocks.stack(Blocks.GRASS));
        for (int i = 0; i < exits.size(); i++) b.place(new PlacedProp(Props.DOOR, i, 0, exits.get(i).name()));
        var contents = route.contents(room);
        if (contents.has(Content.FIGHT)) b.pool(Level.parse("O").pool(Level.PARSED_POOL))
            .mark(new Marker(MarkerKind.MOB, exits.size(), 0, Level.PARSED_POOL));
        if (contents.has(Content.LOOT)) b.place(new PlacedProp(Props.CHEST, exits.size() + 1, 0));
        if (contents.has(Content.CAMPFIRE)) b.place(new PlacedProp(Props.CAMPFIRE, exits.size() + 1, 0));
        int free = exits.size() + 2;
        for (var npc : contents.npcs()) b.place(new PlacedProp(Props.NPC, free++, 0, npc.id()));
        return b.build();
    }

    private static RoomTemplate campfireAt(int depth, Level level) {
        return new RoomTemplate(level, new RoomPlacement(RoomPlacement.Slot.CAMPFIRE, depth, depth, 1));
    }

    private static RoomRequest campfire() {
        return RoomRequest.of(ROUTE.spine(), ROUTE, SEED);
    }

    @Test
    void aMapPlacedAtADepthAndFittingItIsItsCampfireRoom() {
        var here = fitting(ROUTE, 4);
        var rooms = new HandMadeRooms(Map.of("other", campfireAt(LAST + 1, fitting(ROUTE, 5)),
            "here", campfireAt(LAST, here)));
        var built = rooms.answer(campfire()).orElseThrow();
        assertSame(here, built.level());
        assertTrue(built.pin().startsWith("map:here#"), built.pin());
    }

    @Test
    void otherRoomsAndMapsThatDoNotFitAreLeftToOtherSources() {
        var rooms = new HandMadeRooms(Map.of("here", campfireAt(LAST, fitting(ROUTE, 4))));
        assertTrue(rooms.answer(RoomRequest.of(RoomId.boss(LAST), ROUTE, SEED)).isEmpty(), "the boss's room");
        assertTrue(new HandMadeRooms(Map.of("there", campfireAt(LAST + 1, fitting(ROUTE, 4)))).answer(campfire())
            .isEmpty(), "depths no map may go");
        var bare = Level.builder(1, 1).column(0, 0, Blocks.stack(Blocks.GRASS))
            .place(new PlacedProp(Props.CAMPFIRE, 0, 0)).build();
        assertTrue(new HandMadeRooms(Map.of("bare", campfireAt(LAST, bare))).answer(campfire()).isEmpty(),
            "too few doors");
    }

    @Test
    void aPlacementAllowsItsSlotAndDepthRange() {
        var ranged = new RoomPlacement(RoomPlacement.Slot.BOSS, 2, 4, 1);
        assertFalse(ranged.allows(1, RoomPlacement.Slot.BOSS));
        assertTrue(ranged.allows(2, RoomPlacement.Slot.BOSS));
        assertTrue(ranged.allows(4, RoomPlacement.Slot.BOSS));
        assertFalse(ranged.allows(5, RoomPlacement.Slot.BOSS));
        assertFalse(ranged.allows(3, RoomPlacement.Slot.CAMPFIRE));
        var ever = new RoomPlacement(RoomPlacement.Slot.CAMPFIRE, 2, RoomPlacement.NO_LIMIT, 1);
        assertTrue(ever.allows(99, RoomPlacement.Slot.CAMPFIRE));
    }

    /**
     * Whatever maps a player made: only the campfire room and the boss's are ever one of them.
     */
    @Test
    void sideRoomsAndBigAreasAreNeverHandMade() {
        for (int depth = 1; depth < LAST; depth++) {
            var route = Route.of(SEED, depth);
            for (var room : route.rooms()) {
                var request = RoomRequest.of(room, route, SEED);
                var level = new GeneratedRooms().level(request);
                for (var slot : RoomPlacement.Slot.values())
                    assertTrue(new HandMadeRooms(Map.of("map", new RoomTemplate(level,
                        new RoomPlacement(slot, 1, RoomPlacement.NO_LIMIT, 1)))).answer(request).isEmpty(), room.toString());
            }
        }
    }

    @Test
    void severalFittingMapsArePickedByWeightFromTheRoomsSeed() {
        var maps = new LinkedHashMap<String, RoomTemplate>();
        var rare = fitting(ROUTE, 4);
        maps.put("a", campfireAt(LAST, rare));
        maps.put("b", new RoomTemplate(fitting(ROUTE, 5), new RoomPlacement(RoomPlacement.Slot.CAMPFIRE, LAST, LAST, 9)));
        var rooms = new HandMadeRooms(maps);
        int rarely = 0;
        for (long seed = 0; seed < 200; seed++) {
            var request = new RoomRequest(ROUTE.spine(), ROUTE.exits(ROUTE.spine()), ROUTE.contents(ROUTE.spine()),
                campfire().zone(), seed);
            var level = rooms.answer(request).orElseThrow().level();
            assertSame(level, rooms.answer(request).orElseThrow().level(), "the same every visit");
            if (level == rare) rarely++;
        }
        assertTrue(rarely > 0 && rarely < 60, "weight 1 against 9: " + rarely);
    }

    @Test
    void aPinnedMapIsRebuiltWhateverMapsCameSinceButNotOnceChanged() {
        var a = fitting(ROUTE, 4);
        var pin = new HandMadeRooms(Map.of("a", campfireAt(LAST, a))).answer(campfire()).orElseThrow().pin();

        var more = new LinkedHashMap<String, RoomTemplate>();
        for (int i = 0; i < 5; i++) more.put("new" + i, campfireAt(LAST, fitting(ROUTE, 5 + i)));
        more.put("a", campfireAt(LAST + 1, a));
        assertSame(a, new HandMadeRooms(more).rebuild(campfire(), pin).orElseThrow().level(),
            "even once placed elsewhere");

        var changed = new HandMadeRooms(Map.of("a", campfireAt(LAST, fitting(ROUTE, 9))));
        assertTrue(changed.rebuild(campfire(), pin).isEmpty(), "the map changed");
        assertTrue(new HandMadeRooms(Map.of()).rebuild(campfire(), pin).isEmpty(), "the map is gone");
        assertTrue(changed.rebuild(campfire(), GeneratedRooms.PIN).isEmpty(), "not its pin");
    }
}
