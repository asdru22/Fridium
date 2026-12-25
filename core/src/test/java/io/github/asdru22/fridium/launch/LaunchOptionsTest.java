package io.github.asdru22.fridium.launch;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static io.github.asdru22.fridium.launch.LaunchOptions.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

class LaunchOptionsTest {
    private static LaunchOptions of(Map<String, String> properties) {
        return parse(properties::get);
    }

    @Test
    void byDefaultThereAreNoCommandsAndNoSplash() {
        assertEquals(new LaunchOptions(false, true), of(Map.of()));
    }

    @Test
    void aPropertyWithoutAValueIsOn() {
        assertEquals(new LaunchOptions(true, true), of(Map.of(COMMANDS, "", SKIP_SPLASH, "")));
        assertEquals(new LaunchOptions(true, true), of(Map.of(COMMANDS, "true", SKIP_SPLASH, "true")));
    }

    @Test
    void falseIsOff() {
        assertEquals(new LaunchOptions(false, false), of(Map.of(COMMANDS, "false", SKIP_SPLASH, "False")));
    }
}
