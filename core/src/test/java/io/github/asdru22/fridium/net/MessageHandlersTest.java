package io.github.asdru22.fridium.net;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MessageHandlersTest {
    private final List<String> seen = new ArrayList<>();
    private final MessageHandlers<String> handlers = new MessageHandlers<String>()
        .on(Integer.class, (from, m) -> seen.add(from + " " + m));

    @Test
    void handlesAMessageByItsClass() {
        assertTrue(handlers.handle("a", 1));
        assertFalse(handlers.handle("a", "no handler"));
        assertEquals(List.of("a 1"), seen);
    }

    @Test
    void aBoundMessageRunsOnlyWhenAsked() {
        var run = handlers.bind("b", 2).orElseThrow();
        assertTrue(seen.isEmpty());
        run.run();
        assertEquals(List.of("b 2"), seen);
        assertTrue(handlers.bind("b", "no handler").isEmpty());
    }

    @Test
    void aSecondHandlerForAClassIsRefused() {
        assertThrows(IllegalStateException.class, () -> handlers.on(Integer.class, (from, m) -> {
        }));
    }
}
