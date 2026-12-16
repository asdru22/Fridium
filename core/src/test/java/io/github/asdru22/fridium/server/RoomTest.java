package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.net.HeroClass;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RoomTest {
    private static final int HOST = 1, GUEST = 2, LATE = 3;

    private static Room twoSeats() {
        var room = new Room(2);
        assertTrue(room.join(HOST, "ann").isEmpty());
        assertTrue(room.join(GUEST, "bob").isEmpty());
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
        room.join(HOST, "ann");
        room.pick(HOST, HeroClass.WARRIOR);
        assertTrue(room.start(HOST));
        assertEquals("Game already started", room.join(LATE, "cal").orElseThrow());
        assertFalse(room.pick(HOST, HeroClass.ARCHER));
        assertEquals(List.of(HOST), room.connections());
    }

    @Test
    void aFullRoomTurnsNewcomersAway() {
        var room = twoSeats();
        assertEquals("Room is full", room.join(LATE, "cal").orElseThrow());
    }

    @Test
    void namesAreCleanedAndUnique() {
        var room = new Room(4);
        assertTrue(room.join(HOST, "Ann Lee!").isEmpty());
        assertEquals("Ann_Lee", room.name(HOST));
        assertTrue(room.join(GUEST, "ann_lee").isPresent(), "names differ in more than case");
        assertTrue(room.join(LATE, "!!!").isPresent(), "nothing is left of it");
        assertTrue(room.join(LATE, "a_very_long_name_indeed").isEmpty());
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
    void aKeptHeroGoesToWhoeverJoinsUnderItsNameAndStaysTheirs() {
        var room = new Room(2);
        room.reserve("Ann", HeroClass.ARCHER);
        assertTrue(room.join(HOST, "ANN").isEmpty());
        assertEquals("Ann", room.name(HOST), "the saved spelling is kept");
        assertEquals(HeroClass.ARCHER, room.hero(HOST));
        assertFalse(room.pick(HOST, null));
        assertFalse(room.pick(HOST, HeroClass.WARRIOR));
    }

    @Test
    void nobodyElseMayPickAKeptHero() {
        var room = new Room(2);
        room.reserve("Ann", HeroClass.ARCHER);
        room.join(GUEST, "bob");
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
        room.reserve("Ann", HeroClass.ARCHER);
        room.join(GUEST, "bob");
        room.pick(GUEST, HeroClass.WARRIOR);
        assertTrue(room.start(GUEST), "the host may start before everyone came back");
        assertFalse(room.join(LATE, "carl").isEmpty());
        assertTrue(room.join(LATE, "ann").isEmpty());
        assertTrue(room.away().isEmpty());
    }

    @Test
    void aHeroNoLongerKeptFreesItsName() {
        var room = new Room(2);
        room.reserve("Ann", HeroClass.ARCHER);
        assertTrue(room.unreserve("ann"));
        assertFalse(room.unreserve("ann"));
        room.join(HOST, "Ann");
        assertNull(room.hero(HOST));
        assertTrue(room.pick(HOST, HeroClass.ARCHER));
    }
}
