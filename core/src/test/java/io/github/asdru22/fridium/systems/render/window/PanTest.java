package io.github.asdru22.fridium.systems.render.window;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PanTest {
    private final Pan pan = new Pan();

    @Test
    void stillPressIsAClickOnRelease() {
        assertFalse(pan.drag(10, 10, true, true));
        assertTrue(pan.drag(11, 10, false, false));
        assertEquals(0, pan.x());
    }

    @Test
    void draggingMovesAndDoesNotClick() {
        pan.drag(10, 10, true, true);
        pan.drag(30, 15, false, true);
        assertFalse(pan.drag(30, 15, false, false));
        assertEquals(20, pan.x());
        assertEquals(5, pan.y());
    }

    @Test
    void staysInsideBounds() {
        pan.scroll(100);
        pan.clamp(-5, 5, 0, 40);
        assertEquals(40, pan.y());
    }
}
