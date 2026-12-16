package io.github.asdru22.fridium.net;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PlayerNamesTest {
    @Test
    void cleanKeepsLettersDigitsAndUnderscores() {
        assertEquals("Sir_Bob_2", PlayerNames.clean("Sir Bob_2!"));
        assertEquals("", PlayerNames.clean(null));
        assertEquals("", PlayerNames.clean("é!?"));
    }

    @Test
    void cleanCutsToTheMaximum() {
        assertEquals("a".repeat(PlayerNames.MAX), PlayerNames.clean("a".repeat(PlayerNames.MAX + 3)));
    }
}
