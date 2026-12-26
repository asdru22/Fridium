package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.content.npcs.Npcs;
import io.github.asdru22.fridium.level.Marker;
import io.github.asdru22.fridium.level.MarkerKind;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TraderTest {
    /**
     * Any room whose contents name the merchant gets one from its generator, a side room too, and is refused without.
     */
    @Test
    void aGeneratedRoomThatHoldsAMerchantHasOne() {
        var route = Route.of(7, 1);
        var room = RoomRequest.of(route.branch(1).room(1), route, 7);
        var request = new RoomRequest(room.room(), room.exits(), Contents.of(Content.MERCHANT), room.zone(), room.seed());
        var level = new GeneratedRooms().level(request);
        assertEquals(List.of(Npcs.MERCHANT.id()), level.markers(MarkerKind.NPC).stream().map(Marker::ref).toList());
        assertTrue(RoomFit.misfit(request, level).isEmpty());
        assertTrue(Content.MERCHANT.in(level));
        var none = new RoomRequest(room.room(), room.exits(), Contents.NONE, room.zone(), room.seed());
        assertTrue(RoomFit.misfit(none, level).isPresent());
        assertTrue(RoomFit.misfit(request, new GeneratedRooms().level(none)).isPresent());
    }
}
