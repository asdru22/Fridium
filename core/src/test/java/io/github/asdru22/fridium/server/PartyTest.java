package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.content.items.TestItems;
import io.github.asdru22.fridium.content.enchantments.Enchantments;
import io.github.asdru22.fridium.items.Enchant;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.launch.Presets;
import io.github.asdru22.fridium.level.MapFiles;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.server.save.GameSave;
import io.github.asdru22.fridium.server.save.MemorySaveStore;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(TestItems.class)
class PartyTest {
    private static final int ANN = 1, BOB = 2, ANN_AGAIN = 3, NEWCOMER = 4;
    private final MemorySaveStore store = new MemorySaveStore();
    private long now = 1000;

    /**
     * A started new game of Ann (warrior) and Bob (archer), saved in {@link #store}.
     */
    private Party started(Room room) {
        var party = Party.fresh(room, null, store, "game", 7, () -> now);
        assertTrue(room.join(ANN, List.of("ann-pc"), "Ann").isEmpty());
        assertTrue(room.join(BOB, List.of("bob-pc"), "Bob").isEmpty());
        room.pick(ANN, HeroClass.WARRIOR);
        room.pick(BOB, HeroClass.ARCHER);
        assertTrue(room.start(ANN));
        party.bind(ANN);
        party.bind(BOB);
        return party;
    }

    private static Player connected(Party party, int connection) {
        return party.players().get(connection);
    }

    @Test
    void aPlayerWhoLeftIsAwaitedAndGetsItsHeroBackUnderItsName() {
        var room = new Room(2);
        var party = started(room);
        var ann = connected(party, ANN);
        room.leave(ANN);
        party.leave(ANN);
        assertEquals(List.of("Ann"), party.awaited());

        assertTrue(room.join(ANN_AGAIN, List.of("ann-pc"), "ann").isEmpty(), "the room keeps Ann's hero for her");
        assertSame(ann, party.bind(ANN_AGAIN));
        assertTrue(party.awaited().isEmpty());
    }

    @Test
    void leavingAnAwayPlayerBehindStopsTheWaitAndFreesTheName() {
        var room = new Room(2);
        var party = started(room);
        assertFalse(party.leaveBehind("Bob"), "Bob is here");
        room.leave(BOB);
        party.leave(BOB);
        assertTrue(party.leaveBehind("bob"));
        assertTrue(party.awaited().isEmpty());
        assertFalse(room.join(NEWCOMER, List.of("bob-pc"), "Bob").isEmpty(), "the game started and keeps nothing for Bob");
        assertEquals(1, party.toSave().heroes.length);
    }

    @Test
    void aSavedGameComesBackWithEveryHeroAsItWas() {
        var party = started(new Room(2));
        var ann = connected(party, ANN).sheet;
        ann.gainXp(500);
        ann.addCoins(42);
        ann.inventory().store(ItemInstance.plain(TestItems.HELMET).withEnchant(new Enchant(Enchantments.GROWTH, 2)));
        party.reached(connected(party, ANN), "cave");
        party.save();

        var room = new Room(2);
        var restored = Party.restore(room, store, store.load("game"), () -> now);
        assertEquals(List.of("Ann", "Bob"), restored.awaited());
        assertTrue(room.join(ANN, List.of("ann-pc"), "ANN").isEmpty());
        assertEquals(HeroClass.WARRIOR, room.hero(ANN), "Ann's hero is kept for her");
        assertFalse(room.pick(ANN, null), "and cannot be dropped");
        var back = restored.bind(ANN).sheet;

        var before = ann.toData();
        var after = back.toData();
        assertEquals(before.level, after.level);
        assertEquals(before.xp, after.xp);
        assertEquals(before.coins, after.coins);
        assertEquals(before.skillPoints, after.skillPoints);
        assertArrayEquals(before.skills, after.skills);
        assertEquals(ids(before.worn), ids(after.worn));
        assertEquals(ids(before.bag), ids(after.bag));
        assertEquals("cave", restored.destination(MapFiles.TESTROOM, true), "the lobby's door leads back");
        assertEquals(MapFiles.TESTROOM, restored.destination(MapFiles.TESTROOM, false), "other doors lead on");
        assertEquals(List.of("Bob"), restored.awaited());
    }

    private static List<String> ids(Protocol.ItemData[] items) {
        return Arrays.stream(items).map(i -> i.id + Arrays.toString(i.enchants) + Arrays.toString(i.levels)).toList();
    }

    @Test
    void aFullSheetSurvivesTheSave() {
        var room = new Room(2);
        var party = Party.fresh(room, Presets.MAXED, store, "game", 7, () -> now);
        room.join(ANN, List.of("ann-pc"), "Ann");
        room.pick(ANN, HeroClass.ARCHER);
        room.start(ANN);
        var sheet = party.bind(ANN).sheet;
        party.save();
        var back = Party.restore(new Room(2), store, store.load("game"), () -> now).toSave().heroes[0].sheet;
        var before = sheet.toData();
        assertEquals(before.level, back.level);
        assertArrayEquals(before.skills, back.skills);
        assertEquals(ids(before.worn), ids(back.worn));
    }

    @Test
    void aDeadHeroStaysDeadAndIsNotAwaited() {
        var party = started(new Room(2));
        connected(party, BOB).grave = new Grave("cave", 1, 2, 3);
        party.save();

        var room = new Room(2);
        var restored = Party.restore(room, store, store.load("game"), () -> now);
        assertEquals(List.of("Ann"), restored.awaited(), "nobody waits for a dead hero");
        room.join(BOB, List.of("bob-pc"), "Bob");
        assertFalse(restored.canStart(), "only a dead hero is seated");
        var bob = restored.bind(BOB);
        assertEquals(new Grave("cave", 1, 2, 3), bob.grave);
        room.join(ANN, List.of("ann-pc"), "Ann");
        assertTrue(restored.canStart());
    }

    @Test
    void theLobbyIsNoLevelToComeBackTo() {
        var party = started(new Room(2));
        party.reached(connected(party, ANN), MapFiles.LOBBY);
        assertEquals("door", party.destination("door", true));
    }

    @Test
    void theEndOfTheGameDeletesTheSave() {
        var party = started(new Room(2));
        party.save();
        assertNotNull(store.load("game"));
        party.over();
        assertNull(store.load("game"));
        party.save();
        assertNull(store.load("game"), "nothing more is saved");
    }

    @Test
    void aGameWithNoStoreIsNeverSaved() {
        var room = new Room(1);
        var party = Party.fresh(room, null, null, "game", 7, () -> now);
        room.join(ANN, List.of("ann-pc"), "Ann");
        room.pick(ANN, HeroClass.WARRIOR);
        room.start(ANN);
        party.bind(ANN);
        party.save();
        assertTrue(store.list().isEmpty());
    }

    @Test
    void aSaveNamingUnknownContentIsRefused() {
        started(new Room(2)).save();
        GameSave save = store.load("game");
        save.heroes[0].sheet.skills = new String[]{"no_such_skill"};
        assertThrows(IllegalArgumentException.class, () -> Party.restore(new Room(2), store, save, () -> now));
    }

    @Test
    void statisticsGoOnAfterARestore() {
        var party = started(new Room(2));
        party.record().kill(ANN);
        party.record().tick(12);
        now = 2000;
        party.save();
        var save = store.load("game");
        assertEquals(2000, save.played);
        assertEquals(12f, save.seconds);

        var room = new Room(2);
        var restored = Party.restore(room, store, save, () -> now);
        room.join(ANN_AGAIN, List.of("ann-pc"), "Ann");
        restored.bind(ANN_AGAIN);
        restored.record().kill(ANN_AGAIN);
        var summary = restored.record().summary();
        assertEquals(2, summary.players.length);
        assertEquals(2, summary.players[0].kills);
        assertEquals(12f, summary.seconds);
    }

    @Test
    void aPlayerBackUnderANewNameKeepsItsHeroAndTotals() {
        var party = started(new Room(2));
        connected(party, ANN).sheet.addCoins(42);
        party.record().kill(ANN);
        party.save();

        var room = new Room(2);
        var restored = Party.restore(room, store, store.load("game"), () -> now);
        assertTrue(room.join(ANN_AGAIN, List.of("ann-pc"), "Zoe").isEmpty());
        var zoe = restored.bind(ANN_AGAIN);
        assertEquals(42, zoe.sheet.progress().coins());
        assertEquals("Zoe", zoe.name);
        assertEquals(List.of("Bob"), restored.awaited());
        var saved = restored.toSave().heroes;
        assertEquals(2, saved.length);
        assertEquals("Zoe", saved[0].name);
        assertEquals("ann-pc", saved[0].uid);
        assertEquals("Zoe", saved[0].totals.name);
        assertEquals(1, saved[0].totals.kills);
    }

    @Test
    void aSaveWithoutIdsGivesItsHeroesByNameOnceThenById() {
        var party = started(new Room(2));
        connected(party, ANN).sheet.addCoins(42);
        party.record().kill(ANN);
        var old = party.toSave();
        for (var hero : old.heroes) hero.uid = null;

        var room = new Room(2);
        var restored = Party.restore(room, store, old, () -> now);
        assertTrue(room.join(ANN, List.of("new-pc"), "ann").isEmpty());
        assertEquals(42, restored.bind(ANN).sheet.progress().coins());
        var saved = restored.toSave().heroes;
        assertEquals("new-pc", saved[0].uid);
        assertEquals(1, saved[0].totals.kills);
        assertNull(saved[1].uid, "Bob did not come back yet");
        assertNotNull(saved[1].totals);
        room.leave(ANN);
        restored.leave(ANN);
        assertTrue(room.join(ANN_AGAIN, List.of("new-pc"), "Zoe").isEmpty());
        assertEquals(42, restored.bind(ANN_AGAIN).sheet.progress().coins());
    }
}
