package io.github.asdru22.fridium.editor;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.content.npcs.Npcs;
import io.github.asdru22.fridium.text.Text;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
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
    void everyKindOfMarkerThatMustNameSomethingFromAListHasItChosen() {
        var session = new EditorSession(EditorMap.blank(), List.of(), null);
        for (var kind : MarkerKind.values())
            if (kind.ref != MarkerKind.Ref.NONE && kind.ref != MarkerKind.Ref.POOL)
                assertNotNull(session.chosen(kind.ref), kind.id);
        assertEquals(Npcs.MERCHANT.id(), session.chosen(MarkerKind.Ref.NPC));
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

    @Test
    void savingOverAnotherMapTakesAskingTwice(@TempDir Path folder) throws Exception {
        var before = Gdx.files;
        Gdx.files = new FolderFiles(folder);
        try {
            var other = saved("other");
            var file = folder.resolve("maps/other.json");
            var written = Files.readString(file);
            assertTrue(other.save("other"), "its own name needs no warning");

            var session = unsaved();
            Files.writeString(file, "untouched");
            assertFalse(session.save("other"));
            assertEquals("untouched", Files.readString(file));
            session.update(10);
            assertFalse(session.save("other"), "asks again once the warning is gone");
            assertTrue(session.save("other"));
            assertFalse(session.dirty());
            assertEquals(written, Files.readString(file));
            try (var files = Files.list(folder.resolve("maps"))) {
                assertEquals(1, files.count(), "no half-written file stays behind");
            }
        } finally {
            Gdx.files = before;
        }
    }

    private static EditorSession saved(String name) {
        var session = unsaved();
        assertTrue(session.save(name));
        assertFalse(session.dirty(), "saved");
        return session;
    }

    private static EditorSession unsaved() {
        Text.load(new FileHandle(new File("../assets/i18n/strings")));
        var session = new EditorSession(EditorMap.blank(), List.of(), null);
        session.changed();
        return session;
    }
}
