package io.github.asdru22.fridium.server.save;

import io.github.asdru22.fridium.content.route.RoomId;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.server.save.GameSave.SavedRoomId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FileSaveStoreTest {
    @TempDir
    Path folder;

    private static GameSave save(String id, long played) {
        var save = new GameSave();
        save.id = id;
        save.played = played;
        save.room = SavedRoomId.of(RoomId.spine(2));
        var hero = new GameSave.SavedHero();
        hero.name = "Ann";
        hero.sheet = new HeroSheetData();
        hero.sheet.hero = HeroClass.ARCHER;
        hero.sheet.level = 3;
        hero.grave = new GameSave.SavedGrave();
        hero.grave.room = SavedRoomId.of(RoomId.spine(2));
        hero.grave.f = 2.5f;
        save.heroes = new GameSave.SavedHero[]{hero};
        return save;
    }

    @Test
    void aSaveReadsBackAsWritten() {
        var store = new FileSaveStore(folder);
        store.save(save("a", 10));
        var back = store.load("a");
        assertEquals(RoomId.spine(2), SavedRoomId.toRoom(back.room));
        assertEquals(RoomId.spine(2), SavedRoomId.toRoom(back.heroes[0].grave.room));
        assertEquals(GameSave.VERSION, back.version);
        assertEquals("Ann", back.heroes[0].name);
        assertEquals(3, back.heroes[0].sheet.level);
        assertEquals(2.5f, back.heroes[0].grave.f);
    }

    @Test
    void savesListTheLastPlayedFirstAndDeleteLeavesNone() {
        var store = new FileSaveStore(folder);
        store.save(save("old", 10));
        store.save(save("new", 20));
        assertEquals(List.of("new", "old"), store.list().stream().map(s -> s.id).toList());
        store.delete("old");
        store.delete("missing");
        assertEquals(1, store.list().size());
        assertNull(store.load("old"));
    }

    @Test
    void aBrokenFileIsSkipped() throws Exception {
        var store = new FileSaveStore(folder);
        Files.writeString(folder.resolve("bad.json"), "{ not json");
        assertTrue(store.list().isEmpty());
        assertNull(store.load("bad"));
    }

    @Test
    void aFileWithANameNoSaveHasIsSkipped() throws Exception {
        var store = new FileSaveStore(folder);
        store.save(save("a", 10));
        Files.copy(folder.resolve("a.json"), folder.resolve("a - Copy.json"));
        assertEquals(List.of("a"), store.list().stream().map(s -> s.id).toList());
    }

    @Test
    void anIdThatWouldLeaveTheFolderIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> new FileSaveStore(folder).load("../x"));
    }
}
