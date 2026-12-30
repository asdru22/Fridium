package io.github.asdru22.fridium.editor;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.content.level.Ref;
import io.github.asdru22.fridium.content.npcs.Npcs;
import io.github.asdru22.fridium.content.props.Props;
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
    void everyMarkerAndPropThatMustNameSomethingFromAListHasItChosen() {
        var session = new EditorSession(EditorMap.blank(), List.of(), null);
        for (var kind : MarkerKind.values())
            if (kind.ref != Ref.NONE && kind.ref != Ref.POOL)
                assertNotNull(session.chosen(kind.ref), kind.id);
        for (var prop : Props.placeable())
            if (prop.placing().ref() != Ref.NONE) assertNotNull(session.chosen(prop.placing().ref()), prop.id());
        assertEquals(Npcs.MERCHANT.id(), session.chosen(Ref.NPC));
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

    /**
     * The block pointed at is that of the last frame, so a stroke may have taken it away by the time it is picked.
     */
    @Test
    void pickingABlockThatWasJustErasedPicksNothing() {
        var map = EditorMap.blank();
        int middle = EditorMap.MIN_CANVAS / 2;
        assertTrue(map.placeAt(middle, middle, 1, Blocks.ROCK.state()));
        var session = new EditorSession(map, List.of(new BlockTool(Blocks.GRASS, null), new BlockTool(Blocks.ROCK, null)), null);
        var hit = new BlockPicker.Hit(middle, middle, 1, BlockPicker.Face.TOP);
        assertTrue(session.pick(hit));
        assertEquals("rock", session.tool().name());
        assertTrue(map.breakAt(middle, middle, 1));
        assertFalse(session.pick(hit));
        assertEquals("rock", session.tool().name(), "still the last one picked");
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
