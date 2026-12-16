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
        assertEquals(new PlaytestLaunch("testroom", HeroClass.ARCHER, null),
            parse(Map.of(ROOM, "testroom", HERO, "archer")));
        assertEquals(new PlaytestLaunch("cave", HeroClass.values()[0], null), parse(Map.of(ROOM, "cave")));
        assertEquals(new PlaytestLaunch("cave", HeroClass.values()[0], Presets.MID_GAME),
            parse(Map.of(ROOM, "cave", PRESET, "Mid_Game")));
    }

    @Test
    void aHostedGameTakesAPreset() {
        assertEquals(new MultiplayerLaunch(Presets.RICH), parse(Map.of(PRESET, "rich")));
    }

    @Test
    void contradictionsAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> parse(Map.of(CREATIVE, "true", ROOM, "testroom")));
        assertThrows(IllegalArgumentException.class, () -> parse(Map.of(HERO, "archer")));
        assertThrows(IllegalArgumentException.class, () -> parse(Map.of(ROOM, "testroom", HERO, "wizard")));
        assertThrows(IllegalArgumentException.class, () -> parse(Map.of(CREATIVE, "true", PRESET, "maxed")));
        assertThrows(IllegalArgumentException.class, () -> parse(Map.of(ROOM, "testroom", PRESET, "godly")));
    }
}
