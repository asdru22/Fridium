package io.github.asdru22.fridium.net;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class DeviceIdsTest {
    @Test
    void onlyAUuidIsOne() {
        var id = UUID.randomUUID().toString();
        assertEquals(id, DeviceIds.checked(id));
        for (var nonsense : new String[]{null, "", " ", "ann-pc", "\uD800", id + "#2", id + "\n", id.substring(1)})
            assertNull(DeviceIds.checked(nonsense), nonsense);
    }
}
