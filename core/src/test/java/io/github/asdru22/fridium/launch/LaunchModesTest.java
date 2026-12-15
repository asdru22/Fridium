package io.github.asdru22.fridium.launch;

import io.github.asdru22.fridium.net.HeroClass;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static io.github.asdru22.fridium.launch.LaunchModes.*;
import static org.junit.jupiter.api.Assertions.*;

class LaunchModesTest {
    @Test
    void noPropertiesMeanMultiplayer() {
        assertInstanceOf(MultiplayerLaunch.class, parse(Map.of()));
        assertInstanceOf(MultiplayerLaunch.class, parse(Map.of(CREATIVE, "false", ROOM, " ")));
    }

    @Test
    void creativeOnlyEdits() {
        assertInstanceOf(CreativeLaunch.class, parse(Map.of(CREATIVE, "true")));
    }

    @Test
    void aRoomIsPlaytestedAsTheNamedHero() {
        assertEquals(new PlaytestLaunch("testroom", HeroClass.ARCHER), parse(Map.of(ROOM, "testroom", HERO, "archer")));
        assertEquals(new PlaytestLaunch("cave", HeroClass.values()[0]), parse(Map.of(ROOM, "cave")));
    }

    @Test
    void contradictionsAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> parse(Map.of(CREATIVE, "true", ROOM, "testroom")));
        assertThrows(IllegalArgumentException.class, () -> parse(Map.of(HERO, "archer")));
        assertThrows(IllegalArgumentException.class, () -> parse(Map.of(ROOM, "testroom", HERO, "wizard")));
    }
}
