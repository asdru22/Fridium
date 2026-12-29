package io.github.asdru22.fridium.server.save;

import io.github.asdru22.fridium.content.route.RoomId;
import io.github.asdru22.fridium.server.save.GameSave.SavedRoomId;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SavedRoomIdTest {
    @Test
    void aRoomReadsBackFromItsSavedForm() {
        var room = new RoomId(4, 2, 3);
        assertEquals(room, SavedRoomId.toRoom(SavedRoomId.of(room)));
        assertEquals(RoomId.boss(4), SavedRoomId.toRoom(SavedRoomId.of(RoomId.boss(4))));
        var broken = new SavedRoomId();
        assertThrows(IllegalArgumentException.class, () -> SavedRoomId.toRoom(broken));
        assertThrows(IllegalArgumentException.class, () -> SavedRoomId.toRoom(null));
    }
}
