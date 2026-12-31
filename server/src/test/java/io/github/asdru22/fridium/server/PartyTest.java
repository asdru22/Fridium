package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.content.enchantments.Enchantments;
import io.github.asdru22.fridium.content.items.TestItems;
import io.github.asdru22.fridium.content.level.PlacedProp;
import io.github.asdru22.fridium.content.props.Props;
import io.github.asdru22.fridium.content.route.RoomId;
import io.github.asdru22.fridium.items.Enchant;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.server.save.GameSave;
import io.github.asdru22.fridium.server.save.MemorySaveStore;
import io.github.asdru22.fridium.server.save.SavedItem;
import io.github.asdru22.fridium.server.start.Presets;
import io.github.asdru22.fridium.stats.Stat;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(TestItems.class)
class PartyTest {
    private static final int ANN = 1, BOB = 2, ANN_AGAIN = 3, NEWCOMER = 4;
    private final MemorySaveStore store = new MemorySaveStore();
    private long now = 1000;

    /**
     * A started new game of Ann (paladin) and Bob (archer), saved in {@link #store}.
     */
    private Party started(Room room) {
        var party = Party.fresh(room, null, store, "game", 7, () -> now);
        assertTrue(room.join(ANN, "ann-pc", "Ann").isEmpty());
        assertTrue(room.join(BOB, "bob-pc", "Bob").isEmpty());
        room.pick(ANN, HeroClass.PALADIN);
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
    void aPlayerWhoLeftIsAwaitedAndGetsItsHeroBackFromItsComputer() {
        var room = new Room(2);
        var party = started(room);
        var ann = connected(party, ANN);
        room.leave(ANN);
        party.leave(ANN);
        assertEquals(List.of("Ann"), party.awaited());

        assertTrue(room.join(ANN_AGAIN, "ann-pc", "ann").isEmpty(), "the room keeps Ann's hero for her");
        assertSame(ann, party.bind(ANN_AGAIN));
        assertTrue(party.awaited().isEmpty());
    }

    @Test
    void leavingAnAwayPlayerBehindStopsTheWait() {
        var room = new Room(2);
        var party = started(room);
        assertFalse(party.leaveBehind(0, "Bob"), "Bob is here");
        room.leave(BOB);
        party.leave(BOB);
        assertFalse(party.leaveBehind(0, "Ann"), "the list changed since the host saw it");
        assertFalse(party.leaveBehind(1, "Bob"));
        assertTrue(party.leaveBehind(0, "Bob"));
        assertTrue(party.awaited().isEmpty());
        assertFalse(room.join(NEWCOMER, "bob-pc", "Bob").isEmpty(), "the game started and keeps nothing for Bob");
        assertEquals(1, party.toSave().heroes.length);
    }

    @Test
    void aSavedGameComesBackWithEveryHeroAsItWas() {
        var party = started(new Room(2));
        var ann = connected(party, ANN).sheet;
        ann.gainXp(500);
        ann.addCoins(42);
        ann.setBaseStat(Stat.MAX_HEALTH, 250);
        ann.setBaseStat(Stat.LUCK, -1.5);
        ann.inventory().store(ItemInstance.plain(TestItems.HELMET).withEnchant(new Enchant(Enchantments.FOCUS, 2)));
        party.reached(RoomId.spine(2));
        party.save();

        var room = new Room(2);
        var restored = Party.restore(room, store, store.load("game"), () -> now);
        assertEquals(List.of("Ann", "Bob"), restored.awaited());
        assertTrue(room.join(ANN, "ann-pc", "ANN").isEmpty());
        assertEquals(HeroClass.PALADIN, room.hero(ANN), "Ann's hero is kept for her");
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
        assertEquals(Map.of(Stat.MAX_HEALTH, 250.0, Stat.LUCK, -1.5), back.baseStats().changes());
        assertEquals(RoomId.spine(2), restored.entry(), "the lobby's door leads back");
        assertEquals(List.of("Bob"), restored.awaited());
    }

    private static List<String> ids(SavedItem[] items) {
        return Arrays.stream(items).map(i -> i.slot + i.id + Arrays.toString(i.enchants) + Arrays.toString(i.levels)).toList();
    }

    @Test
    void aFullSheetSurvivesTheSave() {
        var room = new Room(2);
        var party = Party.fresh(room, Presets.MAXED, store, "game", 7, () -> now);
        room.join(ANN, "ann-pc", "Ann");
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
        connected(party, BOB).grave = new Grave(new RoomId(1, 2, 1), 1, 2, 3);
        party.save();

        var room = new Room(2);
        var restored = Party.restore(room, store, store.load("game"), () -> now);
        assertEquals(List.of("Ann"), restored.awaited(), "nobody waits for a dead hero");
        room.join(BOB, "bob-pc", "Bob");
        assertFalse(restored.canStart(), "only a dead hero is seated");
        var bob = restored.bind(BOB);
        assertEquals(new Grave(new RoomId(1, 2, 1), 1, 2, 3), bob.grave);
        room.join(ANN, "ann-pc", "Ann");
        assertTrue(restored.canStart());
    }

    @Test
    void thePartysRoomAndEveryRoomReachedAreKeptAfterTheSave() {
        var party = started(new Room(2));
        assertEquals(0, party.depth(), "still in the lobby");
        assertEquals(RoomId.spine(1), party.entry(), "the run starts at the first spine room");
        var branch = new RoomId(2, 1, 1);
        party.reached(RoomId.spine(1));
        party.reached(RoomId.spine(2));
        party.reached(branch);
        assertEquals(2, party.depth());
        assertEquals(branch, party.entry());
        party.levelState(RoomId.spine(2)).use(new PlacedProp(Props.CHEST, 2, 1));
        party.save();

        var restored = Party.restore(new Room(2), store, store.load("game"), () -> now);
        assertEquals(2, restored.depth());
        assertEquals(branch, restored.entry());
        assertEquals(2, restored.toSave().rooms.length, "depth 1 was forgotten when depth 2 was reached");
        assertTrue(restored.levelState(RoomId.spine(2)).used(new PlacedProp(Props.CHEST, 2, 1)));
        assertEquals(party.levelState(branch).rng(new PlacedProp(Props.CHEST, 2, 1), "mob").nextLong(),
            restored.levelState(branch).rng(new PlacedProp(Props.CHEST, 2, 1), "mob").nextLong());
        assertEquals(party.route(2).branches(), restored.route(2).branches(), "the same seed, the same route");
    }

    @Test
    void theGraveOfADepthLeftBehindGoesAndItsHeroStillComesBackAfterAReload() {
        var party = started(new Room(2));
        party.reached(RoomId.spine(1));
        connected(party, BOB).grave = new Grave(RoomId.spine(1), 1, 2, 3);
        party.reached(new RoomId(1, 1, 1));
        assertTrue(connected(party, BOB).dead(), "the same depth: the grave stays");

        party.reached(RoomId.spine(2));
        assertFalse(connected(party, BOB).dead());
        party.save();
        var saved = Arrays.stream(store.load("game").heroes).filter(h -> h.name.equals("Bob")).findFirst()
            .orElseThrow();
        assertNull(saved.grave);
        assertTrue(saved.respawning);
    }

    @Test
    void reachingADeeperDepthForgetsEveryRoomOfTheDepthsBehind() {
        var party = started(new Room(2));
        var chest = new PlacedProp(Props.CHEST, 2, 1);
        party.reached(RoomId.spine(1));
        party.reached(new RoomId(1, 1, 1));
        party.levelState(new RoomId(1, 1, 1)).use(chest);
        party.reached(RoomId.spine(1));
        assertEquals(2, party.toSave().rooms.length, "branches of the same depth are kept");
        assertTrue(party.levelState(new RoomId(1, 1, 1)).used(chest));

        party.reached(RoomId.spine(2));
        assertEquals(1, party.toSave().rooms.length, "only the new depth is kept");
        assertEquals(2, party.toSave().rooms[0].room.depth);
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
        room.join(ANN, "ann-pc", "Ann");
        room.pick(ANN, HeroClass.PALADIN);
        room.start(ANN);
        party.bind(ANN);
        party.save();
        assertTrue(store.list().isEmpty());
    }

    @Test
    void aSaveNamingUnknownContentIsRefused() {
        started(new Room(2)).save();
        GameSave save = store.load("game");
        save.heroes[0].sheet.worn[0].id = "no_such_item";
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
        room.join(ANN_AGAIN, "ann-pc", "Ann");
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
        assertTrue(room.join(ANN_AGAIN, "ann-pc", "Zoe").isEmpty());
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
    void aSaveFromAnotherVersionIsRefused() {
        started(new Room(2)).save();
        GameSave save = store.load("game");
        save.version = GameSave.VERSION - 1;
        assertThrows(IllegalArgumentException.class, () -> Party.restore(new Room(2), store, save, () -> now));
        save.version = GameSave.VERSION + 1;
        assertThrows(IllegalArgumentException.class, () -> Party.restore(new Room(2), store, save, () -> now),
            "saving it again would lose what this version does not know");
    }
}
