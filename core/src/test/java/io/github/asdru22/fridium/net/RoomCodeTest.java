package io.github.asdru22.fridium.net;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class RoomCodeTest {
    @Test
    void aCodeIsReadHoweverItWasTypedOrPasted() {
        for (var typed : new String[]{"K7M4Q", "k7m4q", "K7M-4Q", " k7m 4q\n", "K7M4QAA"})
            assertEquals("K7M4Q", RoomCode.clean(typed), typed);
        assertEquals("", RoomCode.clean(null));
        assertEquals("", RoomCode.clean("0O1IL2Z5S8B -"), "characters no code has");
    }

    @Test
    void onlyAWholeCodeIsComplete() {
        assertTrue(RoomCode.complete("K7M4Q"));
        assertFalse(RoomCode.complete("K7M4"));
        assertFalse(RoomCode.complete(""));
    }

    /**
     * The matchmaker makes the codes: were its characters others, the game would drop some of them.
     */
    @Test
    void theMatchmakerMakesTheSameCodes() throws IOException {
        var source = Files.readString(Path.of("../matchmaker/src/codes.ts"));
        assertTrue(source.contains("ALPHABET = \"" + RoomCode.ALPHABET + "\""));
        assertTrue(source.contains("LENGTH = " + RoomCode.LENGTH + ";"));
    }
}
