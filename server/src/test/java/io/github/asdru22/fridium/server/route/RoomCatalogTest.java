package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.Marker;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.content.level.RoomPlacement;
import io.github.asdru22.fridium.content.route.RoomId;
import io.github.asdru22.fridium.level.RoomTemplate;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class RoomCatalogTest {
    private static final long SEED = 7;
    private static final Route ROUTE = Route.of(SEED, 1);
    private static final RoomRequest SPINE = RoomRequest.of(ROUTE.spine(), ROUTE, SEED);
    private static final Route LAST = Route.of(SEED, Depths.last(SEED));
    private static final RoomRequest CAMPFIRE = RoomRequest.of(LAST.spine(), LAST, SEED);

    private static RoomSource always(Level level, String pin) {
        return request -> Optional.of(new BuiltRoom(level, pin));
    }

    /**
     * A map for the campfire room of {@link #LAST}.
     */
    private static RoomTemplate template(Level level) {
        return new RoomTemplate(level, new RoomPlacement(RoomPlacement.Slot.CAMPFIRE, 1, RoomPlacement.NO_LIMIT, 1));
    }

    @Test
    void theFirstFittingAnswerWins() {
        var map = HandMadeRoomsTest.fitting(ROUTE, 4);
        var catalog = new RoomCatalog(List.of(request -> Optional.empty(), always(map, "a"), new GeneratedRooms()));
        assertSame(map, catalog.build(SPINE, null).level());
    }

    @Test
    void anAnswerThatDoesNotFitOrFailsFallsThrough() {
        var tooFewDoors = Level.parse("#####", "#PD.#", "#####");
        RoomSource failing = request -> {
            throw new IllegalStateException("broken");
        };
        var catalog = new RoomCatalog(List.of(always(tooFewDoors, "bad"), failing, new GeneratedRooms()));
        var built = catalog.build(SPINE, null);
        assertEquals(GeneratedRooms.PIN, built.pin());
        assertTrue(RoomFit.misfit(SPINE, built.level()).isEmpty());
    }

    @Test
    void aRoomIsRebuiltAsPinnedWhileItCanBe() {
        var map = HandMadeRoomsTest.fitting(LAST, 4);
        var pin = new HandMadeRooms(Map.of("a", template(map))).answer(CAMPFIRE).orElseThrow().pin();
        // Generated rooms come first now, yet the room stays the map it was.
        var catalog = new RoomCatalog(List.of(new GeneratedRooms(), new HandMadeRooms(Map.of("a", template(map)))));
        assertSame(map, catalog.build(CAMPFIRE, pin).level());

        var changed = new RoomCatalog(List.of(new HandMadeRooms(Map.of("a", template(HandMadeRoomsTest.fitting(LAST, 6)))),
            new GeneratedRooms()));
        var rebuilt = changed.build(CAMPFIRE, pin);
        assertNotEquals(pin, rebuilt.pin(), "the map changed: built afresh, under another pin");
    }

    @Test
    void contentsMustBeWhatTheRouteSays() {
        for (var room : ROUTE.rooms()) {
            var request = RoomRequest.of(room, ROUTE, SEED);
            var level = new GeneratedRooms().level(request);
            assertTrue(RoomFit.misfit(request, level).isEmpty(), room.toString());
            var other = request.contents().empty() ? Contents.of(Content.LOOT) : Contents.NONE;
            var asked = new RoomRequest(room, request.exits(), other, request.zone(), request.seed());
            assertTrue(RoomFit.misfit(asked, level).isPresent(), room + " asked for " + other);
        }
    }

    /**
     * Doors that name nothing lead to the first exit that opens; the one way on must be among those named.
     */
    @Test
    void aBosssMapNamingExitsMustNameTheWayOnward() {
        var boss = RoomRequest.of(RoomId.boss(LAST.depth()), LAST, SEED);
        var asked = new RoomRequest(boss.room(), boss.exits(), Contents.NONE, boss.zone(), boss.seed());
        var b = Level.builder(3, 1);
        for (int f = 0; f < 3; f++) b.column(f, 0, Blocks.stack(Blocks.GRASS));
        b.mark(new Marker(MarkerKind.DOOR, 0, 0, "entrance")).mark(new Marker(MarkerKind.DOOR, 2, 0, "main"));
        assertEquals(Optional.of("its doors name exits, but none onward"), RoomFit.misfit(asked, b.build()));
    }

    @Test
    void aSpineMapNamingExitsMustNameMain() {
        var exits = ROUTE.exits(ROUTE.spine());
        var b = Level.builder(exits.size() + 2, 1);
        for (int f = 0; f < exits.size() + 2; f++) b.column(f, 0, Blocks.stack(Blocks.GRASS));
        // Every exit gets a door, but only the branch doors are named: the main exit lands on an unnamed one.
        for (int i = 0; i < exits.size(); i++) {
            var way = exits.get(i).way();
            b.mark(new Marker(MarkerKind.DOOR, i, 0, way == Exit.Way.BRANCH ? exits.get(i).name() : Level.PARSED_DOOR));
        }
        var request = new RoomRequest(ROUTE.spine(), exits, Contents.NONE, SPINE.zone(), SEED);
        assertEquals(Optional.of("its doors name exits, but none main"), RoomFit.misfit(request, b.build()));
    }
}
