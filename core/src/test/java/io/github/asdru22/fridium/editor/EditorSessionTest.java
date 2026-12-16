package io.github.asdru22.fridium.editor;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EditorSessionTest {
    @Test
    void undoOnAMapWithoutPoolsGoesBack() {
        var session = new EditorSession(EditorMap.blank(), List.of(), null);
        session.checkpoint();
        session.changed();
        assertTrue(session.undo());
        assertNull(session.pool());
    }

    @Test
    void undoThatRemovesTheChosenPoolChoosesTheFirst() {
        var map = EditorMap.blank();
        var first = map.addPool();
        var session = new EditorSession(map, List.of(), null);
        session.checkpoint();
        map.addPool();
        session.changed();
        session.cyclePool(1);
        assertNotEquals(first, session.pool());

        assertTrue(session.undo());
        assertEquals(first, session.pool());
    }
}
