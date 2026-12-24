package io.github.asdru22.fridium.editor;

import com.badlogic.gdx.files.FileHandle;
import io.github.asdru22.fridium.text.Text;
import org.junit.jupiter.api.Test;

import java.io.File;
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

    @Test
    void leavingUnsavedChangesTakesAskingTwice() {
        var session = unsaved();
        assertFalse(session.leave());
        assertTrue(session.leave());
    }

    @Test
    void leavingAsksAgainOnceTheWarningIsGone() {
        var session = unsaved();
        assertFalse(session.leave());
        session.update(10);
        assertFalse(session.leave());
    }

    @Test
    void leavingAsksAgainAfterAnotherChange() {
        var session = unsaved();
        assertFalse(session.leave());
        session.changed();
        assertFalse(session.leave());
    }

    @Test
    void leavingWithNothingUnsavedNeedsNoWarning() {
        assertTrue(new EditorSession(EditorMap.blank(), List.of(), null).leave());
    }

    private static EditorSession unsaved() {
        Text.load(new FileHandle(new File("../assets/i18n/strings")));
        var session = new EditorSession(EditorMap.blank(), List.of(), null);
        session.changed();
        return session;
    }
}
