package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.random.Seeds;
import io.github.asdru22.fridium.server.save.GameSave;
import org.junit.jupiter.api.Test;

import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.*;

class RoomIdTest {
    @Test
    void onlyTheSpineRoomHasIndexZero() {
        assertTrue(RoomId.spine(3).spine());
        assertFalse(new RoomId(3, 1, 1).spine());
        assertThrows(IllegalArgumentException.class, () -> new RoomId(3, 0, 1), "the spine has one room");
        assertThrows(IllegalArgumentException.class, () -> new RoomId(3, 1, 0), "a branch starts at 1");
        assertThrows(IllegalArgumentException.class, () -> new RoomId(0, 0, 0), "the lobby is no room");
        assertThrows(IllegalArgumentException.class, () -> new RoomId(1, -1, 1));
    }

    @Test
    void aRoomReadsBackFromItsSavedForm() {
        var room = new RoomId(4, 2, 3);
        assertEquals(room, RoomId.of(room.toSave()));
        var broken = new GameSave.SavedRoomId();
        assertThrows(IllegalArgumentException.class, () -> RoomId.of(broken));
        assertThrows(IllegalArgumentException.class, () -> RoomId.of(null));
    }

    @Test
    void eachRoomHasItsOwnSeedTheSameEveryTime() {
        assertEquals(new RoomId(2, 1, 1).seed(7), Seeds.of(7, 2, 1, 1));
        var seeds = new HashSet<Long>();
        for (int depth = 1; depth <= 4; depth++)
            for (int branch = 0; branch <= 3; branch++)
                for (int index = branch == 0 ? 0 : 1; index <= (branch == 0 ? 0 : 3); index++)
                    assertTrue(seeds.add(new RoomId(depth, branch, index).seed(7)));
        assertNotEquals(RoomId.spine(1).seed(7), RoomId.spine(1).seed(8), "another game, other rooms");
    }
}
