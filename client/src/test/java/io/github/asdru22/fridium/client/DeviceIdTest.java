package io.github.asdru22.fridium.client;

import io.github.asdru22.fridium.net.DeviceIds;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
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

    @Test
    void whatNoHostTakesIsReplaced() throws IOException {
        var file = folder.resolve("device.txt");
        Files.writeString(file, "not an id");
        var id = DeviceId.load(file);
        assertEquals(id, DeviceIds.checked(id));
        assertEquals(id, DeviceId.load(file));
    }
}
