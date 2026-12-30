package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.strings.Txt;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RoomTest {
    private static final int HOST = 1, GUEST = 2, LATE = 3;

    private static Room twoSeats() {
        var room = new Room(2);
        assertTrue(room.join(HOST, "ann-pc", "ann").isEmpty());
        assertTrue(room.join(GUEST, "bob-pc", "bob").isEmpty());
        return room;
    }

    @Test
    void tellsWhoLooksForAGameWhoseItIsUntilItIsOver() {
        var room = new Room(2);
        assertTrue(room.info().isEmpty(), "nobody hosts it yet");
        room.join(HOST, "ann-pc", "ann");
        var info = room.info().orElseThrow();
        assertEquals("ann", info.host);
        assertEquals(1, info.players);
        assertEquals(2, info.capacity);
        assertFalse(info.started);
        room.pick(HOST, HeroClass.PALADIN);
        room.start(HOST);
        assertTrue(room.info().orElseThrow().started);
        room.end();
        assertTrue(room.info().isEmpty());
    }

    @Test
    void noTwoPlayersPlayTheSameHero() {
        var room = twoSeats();
        assertTrue(room.pick(HOST, HeroClass.PALADIN));
        assertFalse(room.pick(GUEST, HeroClass.PALADIN));
        assertNull(room.hero(GUEST));
    }

    @Test
    void aDroppedHeroIsFreeAgain() {
        var room = twoSeats();
        room.pick(HOST, HeroClass.PALADIN);
        assertTrue(room.pick(HOST, null));
        assertNull(room.hero(HOST));
        assertTrue(room.pick(GUEST, HeroClass.PALADIN));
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
        room.pick(HOST, HeroClass.PALADIN);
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
        room.join(HOST, "ann-pc", "ann");
        room.pick(HOST, HeroClass.PALADIN);
        assertTrue(room.start(HOST));
        assertEquals(Txt.REFUSED_STARTED, room.join(LATE, "cal-pc", "cal").orElseThrow());
        assertFalse(room.pick(HOST, HeroClass.ARCHER));
        assertEquals(List.of(HOST), room.connections());
    }

    @Test
    void aGameThatIsOverTakesNobodyBack() {
        var room = new Room(4);
        room.reserve("ann-pc", "Ann", HeroClass.ARCHER);
        room.end();
        assertEquals(Txt.REFUSED_OVER, room.join(HOST, "ann-pc", "ann").orElseThrow());
        assertTrue(room.connections().isEmpty());
    }

    @Test
    void reopensOnceEveryoneAsksToPlayAgainAfterTheEnd() {
        var room = new Room(3);
        room.reserve("ann-pc", "ann", HeroClass.PALADIN);
        room.reserve("cal-pc", "cal", HeroClass.MAGE);
        room.join(HOST, "ann-pc", "ann");
        room.join(GUEST, "bob-pc", "bob");
        room.pick(GUEST, HeroClass.ARCHER);
        room.start(HOST);
        assertFalse(room.again(HOST), "the game goes on");
        room.end();
        assertFalse(room.reopen());
        assertTrue(room.again(HOST));
        assertFalse(room.again(HOST), "asked already");
        assertEquals(1, room.state(GUEST).again);
        assertFalse(room.reopen(), "the guest has not asked");
        assertTrue(room.again(GUEST));
        assertTrue(room.reopen());

        assertFalse(room.started());
        assertEquals(List.of(HOST, GUEST), room.connections());
        assertEquals(0, room.state(HOST).again);
        assertNull(room.hero(HOST));
        assertTrue(room.away().isEmpty(), "no hero of the last game is kept");
        assertTrue(room.pick(HOST, HeroClass.MAGE), "a kept hero may be swapped now");
        assertTrue(room.join(LATE, "cal-pc", "cal").isEmpty(), "newcomers may join");
        assertFalse(room.reopen(), "it is open");
    }

    @Test
    void anEmptyRoomDoesNotReopen() {
        var room = new Room(2);
        room.end();
        assertFalse(room.reopen());
    }

    @Test
    void aFullRoomTurnsNewcomersAway() {
        var room = twoSeats();
        assertEquals(Txt.REFUSED_FULL, room.join(LATE, "cal-pc", "cal").orElseThrow());
    }

    @Test
    void namesAreCleanedAndMayRepeat() {
        var room = new Room(4);
        assertTrue(room.join(HOST, "ann-pc", "Ann Lee!").isEmpty());
        assertEquals("Ann_Lee", room.name(HOST));
        assertTrue(room.join(GUEST, "bob-pc", "Ann_Lee").isEmpty(), "a name is only shown");
        assertTrue(room.join(LATE, "cal-pc", "!!!").isPresent(), "nothing is left of it");
        assertTrue(room.join(LATE, "cal-pc", "a_very_long_name_indeed").isEmpty());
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
        assertTrue(room.join(HOST, "ann-pc", "Zoe").isEmpty());
        assertEquals("Zoe", room.name(HOST));
        assertTrue(room.away().isEmpty());
        assertEquals(HeroClass.ARCHER, room.hero(HOST));
        assertFalse(room.pick(HOST, null));
        assertFalse(room.pick(HOST, HeroClass.PALADIN));
    }

    @Test
    void nobodyElseMayPickAKeptHero() {
        var room = new Room(2);
        room.reserve("ann-pc", "Ann", HeroClass.ARCHER);
        room.join(GUEST, "bob-pc", "bob");
        assertFalse(room.pick(GUEST, HeroClass.ARCHER));
        assertTrue(room.pick(GUEST, HeroClass.PALADIN));
        assertEquals(List.of("Ann"), room.away());
        var state = room.state(GUEST);
        assertArrayEquals(new String[]{"Ann"}, state.away);
        assertArrayEquals(new HeroClass[]{HeroClass.ARCHER}, state.awayHeroes);
    }

    @Test
    void aNewcomerCannotTakeTheSeatOfAnAwayPlayer() {
        var room = new Room(2);
        room.reserve("ann-pc", "Ann", HeroClass.ARCHER);
        room.reserve("bob-pc", "Bob", HeroClass.PALADIN);
        assertTrue(room.join(HOST, "ann-pc", "ann").isEmpty());
        assertEquals(Txt.REFUSED_FULL, room.join(LATE, "carl-pc", "carl").orElseThrow());
        assertTrue(room.join(GUEST, "bob-pc", "bob").isEmpty());
    }

    @Test
    void afterTheStartOnlyAPlayerWithAKeptHeroMayJoin() {
        var room = new Room(3);
        room.reserve("ann-pc", "Ann", HeroClass.ARCHER);
        room.join(GUEST, "bob-pc", "bob");
        room.pick(GUEST, HeroClass.PALADIN);
        assertTrue(room.start(GUEST), "the host may start before everyone came back");
        assertFalse(room.join(LATE, "carl-pc", "carl").isEmpty());
        assertTrue(room.join(LATE, "ann-pc", "ann").isEmpty());
        assertTrue(room.away().isEmpty());
    }

    @Test
    void aHeroNoLongerKeptIsFreeToPick() {
        var room = new Room(2);
        room.reserve("ann-pc", "Ann", HeroClass.ARCHER);
        assertTrue(room.unreserve("ann-pc"));
        assertFalse(room.unreserve("ann-pc"));
        room.join(HOST, "ann-pc", "Ann");
        assertNull(room.hero(HOST));
        assertTrue(room.pick(HOST, HeroClass.ARCHER));
    }

    @Test
    void aNameAloneGivesNobodyAKeptHero() {
        var room = new Room(3);
        room.reserve("ann-pc", "Ann", HeroClass.ARCHER);
        assertTrue(room.join(GUEST, "bob-pc", "Ann").isEmpty());
        assertNull(room.hero(GUEST));
        assertEquals(List.of("Ann"), room.away());
    }

    @Test
    void copiesOnOneComputerGetIdsInJoinOrder() {
        var room = new Room(3);
        room.reserve("pc", "Ann", HeroClass.ARCHER);
        room.reserve("pc#2", "Bob", HeroClass.PALADIN);
        assertTrue(room.join(GUEST, "pc", "Bob").isEmpty());
        assertEquals("pc", room.uid(GUEST));
        assertEquals(HeroClass.ARCHER, room.hero(GUEST), "the id decides, not the name");
        assertTrue(room.join(HOST, "pc", "Ann").isEmpty());
        assertEquals("pc#2", room.uid(HOST));
        assertEquals(HeroClass.PALADIN, room.hero(HOST));
        room.leave(GUEST);
        assertTrue(room.join(LATE, "pc", "Cal").isEmpty());
        assertEquals("pc", room.uid(LATE), "a freed id is taken again");
    }

    @Test
    void aPlayerWithNoDeviceGetsANewId() {
        var room = new Room(2);
        assertTrue(room.join(HOST, null, "Ann").isEmpty());
        assertTrue(room.join(GUEST, " ", "Bob").isEmpty());
        assertNotNull(room.uid(HOST));
        assertNotEquals(room.uid(HOST), room.uid(GUEST));
    }

    @Test
    void aPlayerBackBeforeItsLostConnectionEndsGetsItsIdOnceThatEnds() {
        var room = new Room(3);
        room.join(HOST, "ann-pc", "ann");
        room.join(GUEST, "bob-pc", "bob");
        room.pick(GUEST, HeroClass.ARCHER);
        assertTrue(room.join(LATE, "bob-pc", "bob").isEmpty());
        assertEquals("bob-pc#2", room.uid(LATE));
        room.pick(LATE, HeroClass.MAGE);
        room.leave(GUEST);
        assertEquals("bob-pc", room.uid(LATE));
        assertEquals(HeroClass.MAGE, room.hero(LATE), "it keeps what it picked meanwhile");
    }

    @Test
    void aPlayerBackBeforeItsLostConnectionEndsGetsItsSavedHeroOnceThatEnds() {
        var room = new Room(3);
        room.reserve("bob-pc", "bob", HeroClass.ARCHER);
        room.join(HOST, "ann-pc", "ann");
        room.join(GUEST, "bob-pc", "bob");
        assertTrue(room.join(LATE, "bob-pc", "bob").isEmpty());
        room.pick(LATE, HeroClass.MAGE);
        room.leave(GUEST);
        assertEquals("bob-pc", room.uid(LATE));
        assertEquals(HeroClass.ARCHER, room.hero(LATE));
        assertFalse(room.pick(LATE, HeroClass.MAGE), "it is kept for it");
        assertTrue(room.away().isEmpty());
    }

    /**
     * It got the id while its first connection was still thought to be there, and the game started so.
     */
    @Test
    void aPlayerWhoseHeroIsKeptUnderALaterCopyGetsItBackAfterTheStart() {
        var room = new Room(3);
        room.reserve("bob-pc#2", "bob", HeroClass.ARCHER);
        room.join(HOST, "ann-pc", "ann");
        room.pick(HOST, HeroClass.PALADIN);
        assertTrue(room.start(HOST));
        assertTrue(room.join(LATE, "bob-pc", "bob").isEmpty());
        assertEquals("bob-pc#2", room.uid(LATE));
        assertEquals(HeroClass.ARCHER, room.hero(LATE));
    }

    @Test
    void idsStayOnceTheGameStarted() {
        var room = new Room(3);
        room.join(HOST, "pc", "ann");
        room.join(GUEST, "pc", "bob");
        room.pick(HOST, HeroClass.PALADIN);
        room.pick(GUEST, HeroClass.ARCHER);
        room.start(HOST);
        room.leave(HOST);
        assertEquals("pc#2", room.uid(GUEST));
    }
}
