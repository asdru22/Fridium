package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.content.items.WarriorWeapons;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.entities.Item;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.progression.XpDropComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.level.MapFiles;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.net.NetKind;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.net.RecordingOutbox;
import io.github.asdru22.fridium.server.route.RoomId;
import io.github.asdru22.fridium.server.route.RoomLevels;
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
        return started(firstMap, (id, route, seed) -> id.depth() == 1 && id.spine()
            ? Level.parse("##########", "#PD......#", "##########") : Level.parse("#####", "#.P.#", "#####"));
    }

    /**
     * As {@link #started(String)}, but each room built by {@code rooms}.
     */
    private Matches started(String firstMap, RoomLevels rooms) {
        room.join(ANN, "ann-pc", "Ann");
        room.join(BOB, "bob-pc", "Bob");
        room.pick(ANN, HeroClass.WARRIOR);
        room.pick(BOB, HeroClass.ARCHER);
        assertTrue(room.start(ANN));
        party.bind(ANN);
        party.bind(BOB);
        var matches = new Matches(outbox, party, Level.parse("##########", "#PD......#", "##########"), firstMap,
            rooms, new SplittableRandom(1));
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

    /**
     * {@code connection}'s player, and every other living hero of the party, stand next to the door at column
     * {@code f}, then it holds the button on that door for up to 1.5 s, until the party moved: the room it arrives in
     * is not ticked yet.
     */
    private void holdDoorAt(Matches matches, int connection, int f) {
        for (int c : new int[]{ANN, BOB}) if (player(c).hero != null) standAt(c, f == 1 ? 2 : f - 1);
        tickSnapshots(matches);
        var input = new Protocol.Input();
        input.held = seenBy(connection).stream().filter(e -> e.kind == NetKind.DOOR && Math.round(e.f) == f)
            .findFirst().orElseThrow().id;
        matches.handle(connection, input);
        var from = matches.match();
        for (int i = 0; i < Network.TICK_RATE * 3 / 2 && matches.match() == from; i++) matches.tick(Network.TICK);
    }

    /**
     * Rooms where the party can walk out and back: each spine room has its main exit at column 1, left of the hero
     * spawn, the door into branch 1 at column 3, right of it, and an orc far off at column 14; each branch room has one
     * door, the way back, at column 2.
     */
    private Matches withBranch() {
        return started(START, (id, route, seed) -> id.spine()
            ? Level.parse("################", "#DPD..........O#", "################")
            : Level.parse("######", "#PD..#", "######"));
    }

    /**
     * The one mob of the party's match.
     */
    private static Entity mob(Matches matches) {
        return matches.match().world().first(XpDropComponent.class).orElseThrow();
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
    void aRoomStaysAsThePartyLeftItUntilAMainExit() {
        var matches = withBranch();
        holdDoor(matches, ANN);
        assertEquals(FIRST, matches.match().room());
        var spine = matches.match();
        var orc = mob(matches);
        var health = orc.getComponent(HealthComponent.class).orElseThrow();
        health.hurt(health.max() / 2);
        holdDoorAt(matches, ANN, 3);
        var branch = new RoomId(1, 1, 1);
        assertEquals(branch, matches.match().room());
        assertTrue(spine.isEmpty(), "nobody stays behind");
        assertFalse(spine.world().contains(player(ANN).hero), "nor any hero's body");
        var left = orc.getComponent(TransformComponent.class).orElseThrow().pos.cpy();
        double hurt = health.current();

        holdDoorAt(matches, ANN, 2);
        assertSame(spine, matches.match(), "the room the party left");
        assertSame(orc, mob(matches), "the same orc");
        assertEquals(left, orc.getComponent(TransformComponent.class).orElseThrow().pos, "where it stood");
        assertEquals(hurt, health.current(), 1e-9, "as hurt as it was");
        assertTrue(health.current() < health.max());
        var mobs = new int[1];
        spine.world().each(XpDropComponent.class, xp -> mobs[0]++);
        assertEquals(1, mobs[0], "nothing spawned again");
        assertTrue(matches.keeps(branch));

        holdDoorAt(matches, ANN, 1);
        assertEquals(RoomId.spine(2), matches.match().room());
        assertFalse(matches.keeps(FIRST) || matches.keeps(branch), "the depth left behind is forgotten");
        assertTrue(matches.keeps(RoomId.spine(2)));
    }

    @Test
    void lootForOnePlayerStaysItsOwnInAKeptRoomAndAcrossARejoin() {
        var matches = withBranch();
        holdDoor(matches, ANN);
        var spine = matches.match();
        Item.spawnFor(spine.world(), ItemInstance.plain(WarriorWeapons.DULL_SWORD), 10, 1, Level.FLOOR_H,
            player(BOB).uid, spine.ids());
        holdDoorAt(matches, ANN, 3);
        holdDoorAt(matches, ANN, 2);
        assertSame(spine, matches.match());
        tickSnapshots(matches);
        assertEquals(1, seenBy(BOB).stream().filter(e -> e.kind == NetKind.ITEM).count(), "Bob's loot waited for him");
        assertEquals(0, seenBy(ANN).stream().filter(e -> e.kind == NetKind.ITEM).count());

        // Bob comes back on a new connection: the loot is his by his id, not his old connection.
        int again = 3;
        party.leave(BOB);
        matches.leave(BOB);
        room.leave(BOB);
        room.join(again, "bob-pc", "Bob");
        party.bind(again);
        matches.enter(again);
        tickSnapshots(matches);
        assertEquals(1, seenBy(again).stream().filter(e -> e.kind == NetKind.ITEM).count());
        assertEquals(0, seenBy(ANN).stream().filter(e -> e.kind == NetKind.ITEM).count());
    }

    @Test
    void everyRoomOfTheDepthIsSavedWhole() {
        var matches = withBranch();
        holdDoor(matches, ANN);
        var health = mob(matches).getComponent(HealthComponent.class).orElseThrow();
        health.hurt(health.max() / 2);
        double share = health.current() / health.max();
        holdDoorAt(matches, ANN, 3);
        matches.capture();
        var saved = Arrays.stream(party.toSave().rooms).filter(r -> RoomId.of(r.room).equals(FIRST)).findFirst()
            .orElseThrow();
        assertNotNull(saved.contents, "the room the party left, not only its own");
        assertEquals(1, saved.contents.mobs.length);
        assertEquals(share, saved.contents.mobs[0].health, 1e-9);
        assertTrue(Arrays.stream(party.toSave().rooms).allMatch(r -> r.contents != null), "every room entered");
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
