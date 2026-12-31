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
        line.complete(1);
        assertEquals("coin add", line.text());
        line.complete(1);
        assertEquals("coin set", line.text());
        line.complete(1);
        line.complete(1);
        assertEquals("coin add", line.text());
        line.complete(-1);
        assertEquals("coin remove", line.text());
        line.complete(1);
        type(" ");
        line.erase();
        assertEquals("coin add", line.text());
    }

    @Test
    void arrowsHighlightWhatTabWrites() {
        type("coin ");
        assertEquals(0, line.chosen());
        line.move(1);
        assertEquals(1, line.chosen());
        assertEquals("coin ", line.text());
        line.complete(1);
        assertEquals("coin set", line.text());
        line.complete(1);
        assertEquals("coin remove", line.text());
        line.move(1);
        assertEquals(0, line.chosen());
        assertEquals("coin remove", line.text());
        line.move(-1);
        line.move(-1);
        line.complete(1);
        assertEquals("coin set", line.text());
    }

    @Test
    void saysWhatTabWouldAdd() {
        type("coin s");
        assertEquals("et", line.missing());
        line.complete(1);
        assertEquals("", line.missing());
        type(" ");
        assertEquals("", line.missing());
        line.erase();
        for (int i = 0; i < "set".length(); i++) line.erase();
        assertEquals("add", line.missing());
        line.complete(1);
        line.move(1);
        // Tab would replace the word, not add to it.
        assertEquals("", line.missing());
    }

    @Test
    void bringsBackEarlierLines() {
        send("coin add 1");
        send("xp add 5");
        line.move(-1);
        assertEquals("xp add 5", line.text());
        line.move(-1);
        line.move(-1);
        assertEquals("coin add 1", line.text());
        line.move(1);
        assertEquals("xp add 5", line.text());
        line.move(1);
        assertEquals("", line.text());
    }

    @Test
    void arrowsGoThroughEarlierLinesThatHaveOptions() {
        send("xp add 5");
        send("health kill");
        line.move(-1);
        assertEquals("health kill", line.text());
        assertEquals(-1, line.chosen());
        line.move(-1);
        assertEquals("xp add 5", line.text());
        // Once changed it is a new line, whose options they go through.
        line.erase();
        line.erase();
        line.erase();
        line.move(1);
        assertEquals("xp ad", line.text());
        assertEquals(0, line.chosen());
    }

    @Test
    void downFromAnEmptyLineGoesToTheOptionsAndUpBackOutOfThem() {
        send("xp add 5");
        line.move(1);
        assertEquals(1, line.chosen());
        line.move(-1);
        assertEquals(0, line.chosen());
        assertEquals("", line.text());
        line.move(-1);
        assertEquals("xp add 5", line.text());
    }

    @Test
    void downKeepsWhatWasTypedWithoutOptions() {
        type("xp add 5");
        line.move(1);
        assertEquals("xp add 5", line.text());
    }

    /**
     * Sends {@code text} and opens a new line.
     */
    private void send(String text) {
        type(text);
        line.submit();
        line.finish();
        line.open();
    }
}
