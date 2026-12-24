package io.github.asdru22.fridium.client;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class CommandLineTest {
    private final CommandLine line = new CommandLine();

    @BeforeEach
    void open() {
        line.open();
    }

    private void type(String text) {
        for (char c : text.toCharArray()) line.type(c);
    }

    @Test
    void staysOpenUntilTheFrameFinishesIt() {
        type("/xp add 5");
        line.submit();
        assertTrue(line.isOpen());
        assertEquals(Optional.of("xp add 5"), line.finish());
        assertFalse(line.isOpen());
    }

    @Test
    void cancellingSendsNothing() {
        type("xp");
        line.cancel();
        assertEquals(Optional.empty(), line.finish());
        assertFalse(line.isOpen());
    }

    @Test
    void completingGoesThroughTheOptionsAndAround() {
        type("coin ");
        line.complete();
        assertEquals("coin add", line.text());
        line.complete();
        assertEquals("coin set", line.text());
        line.complete();
        line.complete();
        assertEquals("coin add", line.text());
        type(" ");
        line.erase();
        assertEquals("coin add", line.text());
    }

    @Test
    void bringsBackEarlierLines() {
        type("xp add 5");
        line.submit();
        line.finish();
        line.open();
        line.recall(-1);
        line.recall(-1);
        assertEquals("xp add 5", line.text());
        line.recall(1);
        assertEquals("", line.text());
    }
}
