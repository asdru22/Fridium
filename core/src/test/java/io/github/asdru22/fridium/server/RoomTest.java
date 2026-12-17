package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.net.HeroClass;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RoomTest {
    private static final int HOST = 1, GUEST = 2, LATE = 3;

    private static Room twoSeats() {
        var room = new Room(2);
        assertTrue(room.join(HOST, List.of("ann-pc"), "ann").isEmpty());
        assertTrue(room.join(GUEST, List.of("bob-pc"), "bob").isEmpty());
        return room;
    }

    @Test
    void noTwoPlayersPlayTheSameHero() {
        var room = twoSeats();
        assertTrue(room.pick(HOST, HeroClass.WARRIOR));
        assertFalse(room.pick(GUEST, HeroClass.WARRIOR));
        assertNull(room.hero(GUEST));
    }

    @Test
    void aDroppedHeroIsFreeAgain() {
        var room = twoSeats();
        room.pick(HOST, HeroClass.WARRIOR);
        assertTrue(room.pick(HOST, null));
        assertNull(room.hero(HOST));
        assertTrue(room.pick(GUEST, HeroClass.WARRIOR));
    }

    @Test
    void aLeavingPlayerFreesItsHero() {
        var room = twoSeats();
        room.pick(GUEST, HeroClass.ARCHER);
        assertTrue(room.leave(GUEST));
        assertTrue(room.pick(HOST, HeroClass.ARCHER));
    }

    @Test
    void onlyTheHostStartsAndOnlyOnceEveryoneHasAHero() {
        var room = twoSeats();
        room.pick(HOST, HeroClass.WARRIOR);
        assertFalse(room.ready());
        assertFalse(room.start(HOST), "the guest has no hero yet");
        room.pick(GUEST, HeroClass.ARCHER);
        assertTrue(room.ready());
        assertFalse(room.start(GUEST), "only the host starts");
        assertTrue(room.start(HOST));
        assertTrue(room.started());
        assertFalse(room.start(HOST), "it started already");
    }

    @Test
    void aStartedRoomTurnsNewcomersAwayAndKeepsHeroes() {
        var room = new Room(4);
        room.join(HOST, List.of("ann-pc"), "ann");
        room.pick(HOST, HeroClass.WARRIOR);
        assertTrue(room.start(HOST));
        assertEquals("Game already started", room.join(LATE, List.of("cal-pc"), "cal").orElseThrow());
        assertFalse(room.pick(HOST, HeroClass.ARCHER));
        assertEquals(List.of(HOST), room.connections());
    }

    @Test
    void aFullRoomTurnsNewcomersAway() {
        var room = twoSeats();
        assertEquals("Room is full", room.join(LATE, List.of("cal-pc"), "cal").orElseThrow());
    }

    @Test
    void namesAreCleanedAndUnique() {
        var room = new Room(4);
        assertTrue(room.join(HOST, List.of("ann lee!-pc"), "Ann Lee!").isEmpty());
        assertEquals("Ann_Lee", room.name(HOST));
        assertTrue(room.join(GUEST, List.of("ann_lee-pc"), "ann_lee").isPresent(), "names differ in more than case");
        assertTrue(room.join(LATE, List.of("!!!-pc"), "!!!").isPresent(), "nothing is left of it");
        assertTrue(room.join(LATE, List.of("a_very_long_name_indeed-pc"), "a_very_long_name_indeed").isEmpty());
        assertEquals("a_very_long_", room.name(LATE));
    }

    @Test
    void theNextPlayerHostsWhenTheHostLeaves() {
        var room = twoSeats();
        room.leave(HOST);
        room.pick(GUEST, HeroClass.ARCHER);
        assertTrue(room.start(GUEST));
    }

    @Test
    void eachPlayerSeesWhichSeatIsItsOwn() {
        var room = twoSeats();
        room.pick(GUEST, HeroClass.ARCHER);
        var state = room.state(GUEST);
        assertArrayEquals(new String[]{"ann", "bob"}, state.names);
        assertArrayEquals(new HeroClass[]{null, HeroClass.ARCHER}, state.heroes);
        assertEquals(1, state.you);
        assertEquals(0, state.host);
        assertFalse(state.ready);
    }

    @Test
    void aHostedRoomSeatsOnePlayerPerHeroAtMostFour() {
        assertEquals(Math.min(Room.MAX_PLAYERS, HeroClass.values().length), Room.capacity());
    }

    @Test
    void aKeptHeroGoesToItsIdUnderAnyNameAndStaysTheirs() {
        var room = new Room(2);
        room.reserve("ann-pc", "Ann", HeroClass.ARCHER);
        assertTrue(room.join(HOST, List.of("ann-pc"), "Zoe").isEmpty());
        assertEquals("Zoe", room.name(HOST));
        assertTrue(room.away().isEmpty());
        assertEquals(HeroClass.ARCHER, room.hero(HOST));
        assertFalse(room.pick(HOST, null));
        assertFalse(room.pick(HOST, HeroClass.WARRIOR));
    }

    @Test
    void nobodyElseMayPickAKeptHero() {
        var room = new Room(2);
        room.reserve("ann-pc", "Ann", HeroClass.ARCHER);
        room.join(GUEST, List.of("bob-pc"), "bob");
        assertFalse(room.pick(GUEST, HeroClass.ARCHER));
        assertTrue(room.pick(GUEST, HeroClass.WARRIOR));
        assertEquals(List.of("Ann"), room.away());
        var state = room.state(GUEST);
        assertArrayEquals(new String[]{"Ann"}, state.away);
        assertArrayEquals(new HeroClass[]{HeroClass.ARCHER}, state.awayHeroes);
    }

    @Test
    void afterTheStartOnlyAPlayerWithAKeptHeroMayJoin() {
        var room = new Room(3);
        room.reserve("ann-pc", "Ann", HeroClass.ARCHER);
        room.join(GUEST, List.of("bob-pc"), "bob");
        room.pick(GUEST, HeroClass.WARRIOR);
        assertTrue(room.start(GUEST), "the host may start before everyone came back");
        assertFalse(room.join(LATE, List.of("carl-pc"), "carl").isEmpty());
        assertTrue(room.join(LATE, List.of("ann-pc"), "ann").isEmpty());
        assertTrue(room.away().isEmpty());
    }

    @Test
    void aHeroNoLongerKeptFreesItsName() {
        var room = new Room(2);
        room.reserve("ann-pc", "Ann", HeroClass.ARCHER);
        assertTrue(room.unreserve("ann-pc", "ann"));
        assertFalse(room.unreserve("ann-pc", "ann"));
        room.join(HOST, List.of("ann-pc"), "Ann");
        assertNull(room.hero(HOST));
        assertTrue(room.pick(HOST, HeroClass.ARCHER));
    }

    @Test
    void aNameAloneGivesNobodyAKeptHero() {
        var room = new Room(3);
        room.reserve("ann-pc", "Ann", HeroClass.ARCHER);
        assertEquals("Name Ann is taken", room.join(GUEST, List.of("bob-pc"), "Ann").orElseThrow());
        assertTrue(room.join(GUEST, List.of("bob-pc"), "Bob").isEmpty());
        assertNull(room.hero(GUEST));
    }

    @Test
    void aHeroWithNoIdGoesToTheFirstUnderItsName() {
        var room = new Room(3);
        room.reserve(null, "Ann", HeroClass.ARCHER);
        assertTrue(room.join(HOST, List.of("ann-pc"), "ANN").isEmpty());
        assertEquals(HeroClass.ARCHER, room.hero(HOST));
        assertTrue(room.away().isEmpty());
    }

    @Test
    void twoCopiesHoldingTheSameIdsGetDifferentHeroesTheirNamesFirst() {
        var room = new Room(3);
        room.reserve("a", "Ann", HeroClass.ARCHER);
        room.reserve("b", "Bob", HeroClass.WARRIOR);
        assertTrue(room.join(GUEST, List.of("a", "b"), "Bob").isEmpty());
        assertEquals(HeroClass.WARRIOR, room.hero(GUEST));
        assertTrue(room.join(HOST, List.of("a", "b"), "Zoe").isEmpty());
        assertEquals(HeroClass.ARCHER, room.hero(HOST));
        assertEquals("a", room.uid(HOST));
        assertEquals("a", room.state(HOST).uid, "a player is told its own id");
        assertNotEquals("a", room.state(GUEST).uid, "and only its own");
    }

    @Test
    void aNewPlayerKeepsAnIdItHoldsOrGetsANewOne() {
        var room = new Room(3, () -> "new");
        room.reserve("a", "Ann", HeroClass.ARCHER);
        assertTrue(room.join(HOST, List.of("a", "mine"), "Bob").isEmpty());
        assertEquals("a", room.uid(HOST), "Ann's id gives Ann's hero, whatever the name");
        assertTrue(room.join(GUEST, List.of("a"), "Cal").isEmpty());
        assertEquals("new", room.uid(GUEST), "an id in use is not shared");
        assertNull(room.hero(GUEST));
        assertTrue(room.join(LATE, List.of("old"), "Dan").isEmpty());
        assertEquals("old", room.uid(LATE));
    }
}
