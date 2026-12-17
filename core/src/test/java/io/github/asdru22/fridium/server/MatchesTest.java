package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.level.MapFiles;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.net.NetKind;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.net.RecordingOutbox;
import io.github.asdru22.fridium.server.route.RoomId;
import io.github.asdru22.fridium.text.Txt;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

class MatchesTest {
    private static final int ANN = 1, BOB = 2;
    private static final String START = "start";
    private static final RoomId FIRST = RoomId.spine(1);
    /**
     * Ticks a dying hero takes at most before it is despawned; far more than the death animation.
     */
    private static final int DEATH_TICKS = 10 * Network.TICK_RATE;
    private final RecordingOutbox outbox = new RecordingOutbox(ANN, BOB);
    private final Room room = new Room(2);
    private final Party party = Party.fresh(room, null, null, "game", 7, () -> 0);

    /**
     * A started game of Ann, the host, and Bob, both on a first level with id {@code firstMap} whose door, right of the
     * hero spawn, leads into the run, to {@link #FIRST}; every room is an empty one with no door. The first level runs
     * on to the right, far enough to be out of {@link io.github.asdru22.fridium.entities.Door#GATHER}.
     */
    private Matches started(String firstMap) {
        room.join(ANN, "ann-pc", "Ann");
        room.join(BOB, "bob-pc", "Bob");
        room.pick(ANN, HeroClass.WARRIOR);
        room.pick(BOB, HeroClass.ARCHER);
        assertTrue(room.start(ANN));
        party.bind(ANN);
        party.bind(BOB);
        var matches = new Matches(outbox, party, Level.parse("##########", "#PD......#", "##########"), firstMap,
            (id, route, seed) -> id.depth() == 1 && id.spine()
                ? Level.parse("##########", "#PD......#", "##########") : Level.parse("#####", "#.P.#", "#####"),
            new SplittableRandom(1));
        matches.start();
        matches.tick(Network.TICK);
        return matches;
    }

    private Player player(int connection) {
        return party.players().get(connection);
    }

    /**
     * The entities in the newest snapshot {@code connection} got.
     */
    private List<Protocol.EntityState> seenBy(int connection) {
        var snapshots = outbox.to(connection, Protocol.Snapshot.class);
        assertFalse(snapshots.isEmpty(), "no snapshot for " + connection);
        return Arrays.asList(snapshots.getLast().entities);
    }

    private int doorSeenBy(int connection) {
        return seenBy(connection).stream().filter(e -> e.kind == NetKind.DOOR).findFirst().orElseThrow().id;
    }

    private long heroesSeenBy(int connection) {
        return seenBy(connection).stream().filter(e -> e.kind == NetKind.HERO).count();
    }

    /**
     * {@code connection}'s player holds the button on the door it sees for 1.5 s.
     */
    private void holdDoor(Matches matches, int connection) {
        var input = new Protocol.Input();
        input.held = doorSeenBy(connection);
        matches.handle(connection, input);
        for (int i = 0; i < Network.TICK_RATE * 3 / 2; i++) matches.tick(Network.TICK);
    }

    private void tickSnapshots(Matches matches) {
        outbox.clear();
        for (int i = 0; i < Network.SNAPSHOT_EVERY; i++) matches.tick(Network.TICK);
    }

    private static void kill(Player player) {
        player.hero.getComponent(HealthComponent.class).orElseThrow().hurt(Double.MAX_VALUE);
    }

    private void standAt(int connection, float f) {
        player(connection).hero.getComponent(TransformComponent.class).orElseThrow().pos.x = f;
    }

    @Test
    void aDoorOpensOnlyWithThePartyGatheredAndTakesEveryone() {
        var matches = started(START);
        standAt(BOB, 8);
        holdDoor(matches, ANN);
        assertNull(matches.match().room(), "Bob is too far");
        var denied = outbox.to(ANN, Protocol.Denied.class);
        assertEquals(1, denied.size());
        assertEquals(Txt.DOOR_GATHER, denied.getFirst().reason);

        standAt(BOB, 3);
        holdDoor(matches, ANN);
        assertEquals(FIRST, matches.match().room());
        assertTrue(matches.match().has(ANN) && matches.match().has(BOB));
        assertEquals(FIRST, party.entry(), "the party's last room");
        tickSnapshots(matches);
        assertEquals(2, heroesSeenBy(ANN));
    }

    @Test
    void theDeadNeitherHoldTheDoorNorStayBehindAndTheGameEndsWithNobodyAlive() {
        var matches = started(START);
        outbox.clear();
        kill(player(BOB));
        for (int i = 0; i < DEATH_TICKS; i++) matches.tick(Network.TICK);
        assertFalse(matches.over(), "Ann lives");
        holdDoor(matches, ANN);
        assertEquals(FIRST, matches.match().room());
        assertTrue(matches.match().has(BOB), "Bob watches Ann on the new level");
        assertFalse(outbox.to(BOB, Protocol.LevelData.class).isEmpty(), "Bob gets the level he watches");
        assertTrue(outbox.to(BOB, Protocol.Welcome.class).isEmpty(), "but no hero in it");

        kill(player(ANN));
        for (int i = 0; i < DEATH_TICKS && !matches.over(); i++) matches.tick(Network.TICK);
        assertTrue(matches.over());
        assertEquals(1, outbox.to(RecordingOutbox.ALL, Protocol.GameSummary.class).size());
        outbox.clear();
        matches.tick(Network.TICK);
        assertTrue(outbox.to(ANN).isEmpty() && outbox.to(BOB).isEmpty(), "nothing more once over");
    }

    @Test
    void theDeadComeBackWithAThirdOfTheirHealthThroughAMainExitOnly() {
        var matches = started(START);
        holdDoor(matches, ANN);
        kill(player(BOB));
        for (int i = 0; i < DEATH_TICKS; i++) matches.tick(Network.TICK);
        assertTrue(player(BOB).dead());
        holdDoor(matches, ANN);
        assertEquals(RoomId.spine(2), matches.match().room());
        assertFalse(player(BOB).dead());
        var health = player(BOB).hero.getComponent(HealthComponent.class).orElseThrow();
        assertEquals(health.max() * 0.3, health.current(), 1e-6);
        assertNull(player(BOB).grave);
    }

    @Test
    void anyoneOpensTheLobbyDoorWithThePartyThereAndItLeadsWhereThePartyGot() {
        var matches = started(MapFiles.LOBBY);
        holdDoor(matches, BOB);
        assertEquals(FIRST, matches.match().room());
        assertTrue(matches.match().has(ANN) && matches.match().has(BOB));
    }

    @Test
    void aPlayerComingBackJoinsTheParty() {
        var matches = started(MapFiles.LOBBY);
        holdDoor(matches, ANN);
        party.leave(BOB);
        matches.leave(BOB);
        party.bind(BOB);
        matches.enter(BOB);
        assertEquals(FIRST, matches.match().room());
        assertTrue(matches.match().has(BOB));
    }

    @Test
    void theGameGoesOnWithNobodyConnectedAndTheirLevelWaits() {
        var matches = started(START);
        holdDoor(matches, ANN);
        for (int connection : new int[]{ANN, BOB}) {
            party.leave(connection);
            matches.leave(connection);
        }
        for (int i = 0; i < DEATH_TICKS; i++) matches.tick(Network.TICK);
        assertFalse(matches.over(), "nobody died");
        party.bind(BOB);
        matches.enter(BOB);
        assertEquals(FIRST, matches.match().room());
        assertTrue(matches.match().has(BOB));
    }
}
