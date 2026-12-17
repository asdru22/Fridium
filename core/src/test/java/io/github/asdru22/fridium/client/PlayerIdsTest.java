package io.github.asdru22.fridium.client;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PlayerIdsTest {
    @TempDir
    Path folder;

    @Test
    void eachGameKeepsItsOwnIdsOnceEach() {
        var file = folder.resolve("made/players.txt");
        var ids = new PlayerIds(file);
        assertEquals(List.of(), ids.of("save1"));
        ids.remember("save1", "340");
        ids.remember("save2", "305");
        ids.remember("save1", "340");
        ids.remember("save1", "341");
        ids.remember(null, "1");
        ids.remember("save1", null);
        var again = new PlayerIds(file);
        assertEquals(List.of("340", "341"), again.of("save1"));
        assertEquals(List.of("305"), again.of("save2"));
        assertEquals(List.of(), again.of(null));
    }
}
