package io.github.asdru22.fridium.client;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class DeviceIdTest {
    @TempDir
    Path folder;

    @Test
    void madeOnceThenKept() {
        var file = folder.resolve("made/device.txt");
        var id = DeviceId.load(file);
        assertFalse(id.isBlank());
        assertEquals(id, DeviceId.load(file));
        assertNotEquals(id, DeviceId.load(folder.resolve("other/device.txt")));
    }
}
