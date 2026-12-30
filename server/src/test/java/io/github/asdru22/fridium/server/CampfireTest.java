package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.level.TombstoneComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.props.Props;
import io.github.asdru22.fridium.content.route.RoomId;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.net.RecordingOutbox;
import io.github.asdru22.fridium.net.SentProps;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.server.route.Depths;
import io.github.asdru22.fridium.server.save.MemorySaveStore;
import io.github.asdru22.fridium.strings.Txt;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The campfire of the room before the boss's, on the map the game ships with, in a whole {@link Match}.
 */
class CampfireTest {
    private static final int ANN = 1, BOB = 2, ANN_AGAIN = 3;
    private static final long SEED = 7;
    private static final RoomId ROOM = RoomId.spine(Depths.last(SEED));
    /**
     * Ticks a dying hero takes at most before it has a grave.
     */
    private static final int DEATH_TICKS = 10 * Network.TICK_RATE;
    private final RecordingOutbox outbox = new RecordingOutbox(ANN, BOB, ANN_AGAIN);
    private final MemorySaveStore store = new MemorySaveStore();

    private static Party seated(Party party, Room room, int... connections) {
        for (int c : connections) {
            assertTrue(room.join(c, c == BOB ? "bob-pc" : "ann-pc", c == BOB ? "Bob" : "Ann").isEmpty());
            if (room.hero(c) == null) room.pick(c, c == BOB ? HeroClass.ARCHER : HeroClass.PALADIN);
        }
        assertTrue(room.start(connections[0]));
        for (int c : connections) party.bind(c);
        return party;
    }

    private Party fresh() {
        var room = new Room(2);
        return seated(Party.fresh(room, null, store, "game", SEED, () -> 1000), room, ANN, BOB);
    }

    private Party reloaded(Party party) {
        party.save();
        var room = new Room(2);
        return seated(Party.restore(room, store, store.load("game"), () -> 1000), room, ANN, BOB);
    }

    /**
     * A match in the campfire room with the whole {@code party}, every hero beside the fire.
     */
    private Match entered(Party party) {
        var match = new Match(Place.room(ROOM, Depths.map("campfire"), party.route(ROOM.depth())),
            party.levelState(ROOM), new PartySize(2), outbox, new SplittableRandom(1), party.record());
        for (var entry : party.players()) {
            match.enter(entry.key, entry.value);
            besideFire(match, entry.value);
        }
        return match;
    }

    private static void besideFire(Match match, Player player) {
        var fire = match.level().props(Props.CAMPFIRE).getFirst();
        player.hero.getComponent(TransformComponent.class).orElseThrow().pos.set(fire.f() - 1, fire.g(), 1);
    }

    private static HealthComponent health(Party party, int connection) {
        return party.players().get(connection).hero.getComponent(HealthComponent.class).orElseThrow();
    }

    /**
     * Brings the hero of {@code connection} to {@code share} of its max health.
     */
    private static void hurtTo(Party party, int connection, double share) {
        var health = health(party, connection);
        health.set(health.max() * share);
    }

    /**
     * The campfires in the newest snapshot {@code connection} got.
     */
    private List<Protocol.EntityState> seenBy(Match match, int connection) {
        outbox.clear();
        for (int i = 0; i < Network.SNAPSHOT_EVERY; i++) match.tick(Network.TICK);
        return Arrays.stream(outbox.to(connection, Protocol.Snapshot.class).getLast().entities)
            .filter(e -> SentProps.is(e, Props.CAMPFIRE)).toList();
    }

    private void assertSees(Match match, int connection, String names) {
        assertEquals(Collections.singletonList(names), seenBy(match, connection).stream().map(e -> e.names).toList());
    }

    /**
     * {@code connection}'s player holds the button on the fire for {@code seconds}, then lets go.
     */
    private void hold(Match match, int connection, float seconds) {
        var input = new Protocol.Input();
        input.held = seenBy(match, connection).getFirst().id;
        Asks.input(match, connection, input);
        for (int i = 0; i < Math.round(seconds * Network.TICK_RATE); i++) match.tick(Network.TICK);
        Asks.input(match, connection, new Protocol.Input());
        match.tick(Network.TICK);
    }

    @Test
    void itHealsHalfOfTheHerosOwnHealthOnceAndSaysSoToThatPlayerOnly() {
        var party = fresh();
        var match = entered(party);
        assertSees(match, ANN, null);
        hurtTo(party, ANN, 0.2);
        hurtTo(party, BOB, 0.3);
        match.takeSaveDue();
        hold(match, ANN, Props.CAMPFIRE.hold().seconds() / 2);
        assertEquals(0.2, health(party, ANN).current() / health(party, ANN).max(), 0.05, "let go too soon");
        assertFalse(match.takeSaveDue());

        hold(match, ANN, Props.CAMPFIRE.hold().seconds() + 0.1f);
        assertEquals(0.7, health(party, ANN).current() / health(party, ANN).max(), 0.05);
        assertEquals(0.3, health(party, BOB).current() / health(party, BOB).max(), 0.05, "nobody else is healed");
        assertTrue(match.takeSaveDue(), "saved at once, so closing the game never brings it back");
        assertSees(match, ANN, Props.ASHES);
        assertSees(match, BOB, null);

        double before = health(party, ANN).current();
        outbox.clear();
        hold(match, ANN, 2 * Props.CAMPFIRE.hold().seconds());
        assertEquals(before, health(party, ANN).current(), health(party, ANN).max() * 0.1, "only once");
        assertTrue(outbox.to(ANN, Protocol.Denied.class).isEmpty(), "ashes speak for themselves");

        hold(match, BOB, Props.CAMPFIRE.hold().seconds() + 0.1f);
        assertEquals(0.8, health(party, BOB).current() / health(party, BOB).max(), 0.05, "each hero has its own use");
    }

    /**
     * The button is still down when the hold ends: that must neither start another nor say anything.
     */
    @Test
    void holdingOnAfterItHealedDoesNothingMore() {
        var party = fresh();
        var match = entered(party);
        hurtTo(party, ANN, 0.9);
        hold(match, ANN, 3 * Props.CAMPFIRE.hold().seconds());
        assertEquals(health(party, ANN).max(), health(party, ANN).current(), 1e-6);
        assertTrue(outbox.to(ANN, Protocol.Denied.class).isEmpty());
        assertSees(match, ANN, Props.ASHES);
    }

    @Test
    void aHeroAtFullHealthIsRefusedAndKeepsItsUse() {
        var party = fresh();
        var match = entered(party);
        assertSees(match, ANN, null);
        // The merchant rolled its stock as the party came in, which is saved.
        match.takeSaveDue();
        hold(match, ANN, Props.CAMPFIRE.hold().seconds() + 0.5f);
        assertEquals(List.of(Txt.CAMPFIRE_FULL_HEALTH),
            outbox.to(ANN, Protocol.Denied.class).stream().map(d -> d.reason).toList());
        assertFalse(match.takeSaveDue());
        assertSees(match, ANN, null);
        hurtTo(party, ANN, 0.2);
        hold(match, ANN, Props.CAMPFIRE.hold().seconds() + 0.1f);
        assertEquals(0.7, health(party, ANN).current() / health(party, ANN).max(), 0.05);
    }

    @Test
    void itStaysUsedForAPlayerOnANewConnection() {
        var party = fresh();
        var match = entered(party);
        hurtTo(party, ANN, 0.2);
        hold(match, ANN, Props.CAMPFIRE.hold().seconds() + 0.1f);
        var ann = match.leave(ANN).orElseThrow();
        match.enter(ANN_AGAIN, ann);
        assertSees(match, ANN_AGAIN, Props.ASHES);
        assertSees(match, BOB, null);
    }

    @Test
    void itStaysUsedInAReloadedGame() {
        var party = fresh();
        var match = entered(party);
        hurtTo(party, ANN, 0.2);
        hold(match, ANN, Props.CAMPFIRE.hold().seconds() + 0.1f);
        var again = entered(reloaded(party));
        assertSees(again, ANN, Props.ASHES);
        assertSees(again, BOB, null);
        assertSees(entered(reloaded(reloaded(party))), ANN, Props.ASHES);
    }

    @Test
    void itBringsNobodyBack() {
        var party = fresh();
        var match = entered(party);
        var bob = party.players().get(BOB);
        health(party, BOB).hurt(Double.MAX_VALUE);
        for (int i = 0; i < DEATH_TICKS && match.world().first(TombstoneComponent.class).isEmpty(); i++)
            match.tick(Network.TICK);
        assertTrue(bob.dead());
        hurtTo(party, ANN, 0.2);
        hold(match, ANN, Props.CAMPFIRE.hold().seconds() + 0.1f);
        assertTrue(bob.dead());
        assertTrue(match.world().first(TombstoneComponent.class).isPresent());
    }
}
