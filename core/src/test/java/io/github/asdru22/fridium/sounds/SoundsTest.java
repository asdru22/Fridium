package io.github.asdru22.fridium.sounds;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class SoundsTest {
    private static final Path FOLDER = Path.of("../assets/sounds");
    /**
     * Starts a Vorbis file's first header; its version, 4 bytes, and its number of channels, 1 byte, follow.
     */
    private static final String VORBIS = "\u0001vorbis";

    /**
     * Only mono sounds can be panned.
     */
    @Test
    void everyFileIsMonoVorbis() throws IOException {
        assertFalse(Sounds.ALL.isEmpty());
        for (var sound : Sounds.ALL) {
            for (var file : sound.files()) {
                var bytes = Files.readAllBytes(FOLDER.resolve(file + ".ogg"));
                int header = new String(bytes, StandardCharsets.ISO_8859_1).indexOf(VORBIS);
                assertTrue(header >= 0, file + " is not Vorbis");
                assertEquals(1, bytes[header + VORBIS.length() + 4], file + " is not mono");
            }
        }
    }
}
