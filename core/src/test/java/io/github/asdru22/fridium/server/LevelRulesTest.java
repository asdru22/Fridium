package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.level.MapFiles;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LevelRulesTest {
    @Test
    void timeFlowsOnlyInANewGamesLobby() {
        assertFalse(LevelRules.of(MapFiles.LOBBY, false).timeStopped(), "a new game's lobby lets mana refill");
        assertTrue(LevelRules.of(MapFiles.LOBBY, true).timeStopped(), "a rejoined lobby keeps heroes as they left");
        assertSame(LevelRules.RUN, LevelRules.of("some_map", false));
    }
}
