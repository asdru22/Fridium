package io.github.asdru22.fridium.server;

import com.badlogic.gdx.utils.IntMap;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.StrikeComponent;
import io.github.asdru22.fridium.components.level.DoorComponent;
import io.github.asdru22.fridium.components.level.SpawnMarkerComponent;
import io.github.asdru22.fridium.components.net.NetKind;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.items.TestItems;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.Marker;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.content.route.RoomId;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.entities.EnemySpawner;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.net.RecordingOutbox;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.server.route.Exit;
import io.github.asdru22.fridium.server.start.HeroStart;
import io.github.asdru22.fridium.strings.Txt;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Doors a fight keeps shut, in a whole {@link Match}.
 */
@ExtendWith(TestItems.class)
class LockedDoorsTest {
    private static final int ME = 1, FRIEND = 2;
    private static final RoomId ROOM = RoomId.spine(2), NEXT = RoomId.spine(3);
    /**
     * Two doors by the hero; two guards walled off six tiles from the first and one mob far from them.
     */
    private static final Level LEVEL = Level.parse(
        "######################",
        "#.....#OO............#",
        "#DP...#............O.#",
        "#D....#..............#",
        "######################");

    private final RecordingOutbox outbox = new RecordingOutbox(ME, FRIEND);
    private final IntMap<Player> players = new IntMap<>();
    private final GameRecord record = new GameRecord();
    private final LevelState state = new LevelState(7);

    private Match match(Exit.Way upper, Exit.Way lower, RoomId room) {
        var doors = new LinkedHashMap<Marker, Exit>();
        for (var marker : LEVEL.markers(MarkerKind.DOOR))
            doors.put(marker, new Exit(marker.g() == 2 ? upper : lower, NEXT));
        var match = new Match(new Place(room, LEVEL, doors, null, LevelRules.RUN), state, PartySize.SOLO, outbox,
            new SplittableRandom(1), record);
        join(match, ME);
        return match;
    }

    private Match spine() {
        var match = match(Exit.Way.MAIN, Exit.Way.BRANCH, ROOM);
        match.tick(Network.TICK);
        return match;
    }

    private void join(Match match, int connection) {
        players.put(connection, new Player("pc" + connection, "p" + connection,
            HeroSheet.of(HeroStart.basic(HeroClass.values()[0]))));
        record.join(connection, "pc" + connection, "p" + connection, HeroClass.values()[0], 0);
        match.enter(connection, players.get(connection));
    }

    private static Entity door(Match match, int g) {
        var found = new ArrayList<Entity>();
        match.world().eachEntity(DoorComponent.class, TransformComponent.class, (e, door, t) -> {
            if (Math.round(t.pos.y) == g) found.add(e);
        });
        return found.getFirst();
    }

    private static boolean shut(Match match, int g) {
        return door(match, g).getComponent(DoorComponent.class).orElseThrow().shut;
    }

    /**
     * The mobs from markers with f from {@code from} on and below {@code to}.
     */
    private static List<Entity> mobs(Match match, int from, int to) {
        var mobs = new ArrayList<Entity>();
        match.world().eachEntity(SpawnMarkerComponent.class, HealthComponent.class, (e, mob, health) -> {
            if (mob.marker().f() >= from && mob.marker().f() < to) mobs.add(e);
        });
        return mobs;
    }

    private static List<Entity> guards(Match match) {
        return mobs(match, 0, 10);
    }

    private static void kill(Entity e) {
        e.getComponent(HealthComponent.class).orElseThrow().hurt(Double.MAX_VALUE);
    }

    /**
     * The snapshots that reached {@code connection}, sent to it alone or to everyone.
     */
    private List<Protocol.Snapshot> snapshots(int connection) {
        var snapshots = new ArrayList<>(outbox.to(RecordingOutbox.ALL, Protocol.Snapshot.class));
        snapshots.addAll(outbox.to(connection, Protocol.Snapshot.class));
        return snapshots;
    }

    private int netId(int connection) {
        int id = -1;
        for (var snapshot : snapshots(connection))
            for (var e : snapshot.entities) if (e.kind == NetKind.DOOR && Math.round(e.g) == 2) id = e.id;
        assertTrue(id >= 0, "door in no snapshot");
        return id;
    }

    private void hold(Match match, int connection, float seconds) {
        var input = new Protocol.Input();
        input.held = netId(connection);
        Asks.input(match, connection, input);
        for (int i = 0; i < Math.round(seconds * Network.TICK_RATE); i++) match.tick(Network.TICK);
    }

    private Protocol.EntityState lastSent(int g) {
        Protocol.EntityState door = null;
        for (var snapshot : snapshots(ME))
            for (var e : snapshot.entities) if (e.kind == NetKind.DOOR && Math.round(e.g) == g) door = e;
        return door;
    }

    @Test
    void theMainExitIsShutUntilItsGuardsAreDeadAndTheRestOfTheRoomIsOptional() {
        var match = spine();
        assertTrue(shut(match, 2));
        assertFalse(shut(match, 1), "a branch door of a spine room");
        assertTrue(lastSent(2).shut);
        assertFalse(lastSent(1).shut);

        kill(guards(match).get(0));
        match.tick(Network.TICK);
        assertTrue(shut(match, 2), "one guard lives");
        kill(guards(match).get(0));
        kill(guards(match).get(1));
        match.tick(Network.TICK);
        assertFalse(shut(match, 2));
        assertEquals(1, mobs(match, 10, 30).size(), "the far mob lives on");
        match.tick(Network.TICK);
        assertFalse(lastSent(2).shut);
    }

    @Test
    void aSideRoomIsShutWhileAnyOfItsMobsLives() {
        var match = match(Exit.Way.BACK, Exit.Way.ON, new RoomId(2, 1, 1));
        match.tick(Network.TICK);
        guards(match).forEach(LockedDoorsTest::kill);
        match.tick(Network.TICK);
        assertTrue(shut(match, 2));
        assertTrue(shut(match, 1));
        mobs(match, 10, 30).forEach(LockedDoorsTest::kill);
        match.tick(Network.TICK);
        assertFalse(shut(match, 2));
        assertFalse(shut(match, 1));
    }

    @Test
    void theLevelTheGameStartsOnIsNeverLocked() {
        var match = match(Exit.Way.MAIN, Exit.Way.BACK, null);
        match.tick(Network.TICK);
        assertFalse(shut(match, 2));
        assertFalse(shut(match, 1));
    }

    @Test
    void aShutDoorSaysSoRatherThanAskingThePartyToGather() {
        var match = spine();
        join(match, FRIEND);
        players.get(FRIEND).hero.getComponent(TransformComponent.class).orElseThrow().pos.x = 5;
        match.tick(Network.TICK);
        hold(match, ME, 2);
        assertTrue(match.takeCrossings().isEmpty());
        var denied = outbox.to(ME, Protocol.Denied.class);
        assertEquals(1, denied.size());
        assertEquals(Txt.DOOR_SHUT, denied.getFirst().reason);
    }

    @Test
    void theDoorOpensAsTheLastGuardStartsDyingAndTheHoldCountsFromThen() {
        var match = spine();
        hold(match, ME, 3);
        var guards = guards(match);
        guards.forEach(LockedDoorsTest::kill);
        match.tick(Network.TICK);
        assertTrue(guards.getFirst().hasComponent(DyingComponent.class), "still in the world");
        assertTrue(match.world().contains(guards.getFirst()));
        assertFalse(shut(match, 2));
        assertTrue(match.takeCrossings().isEmpty(), "the time held on the shut door counts for nothing");
        for (int i = 0; i < Network.TICK_RATE + 1; i++) match.tick(Network.TICK);
        assertEquals(List.of(new Match.Crossing(ME, NEXT)), match.takeCrossings());
    }

    @Test
    void aSummonedMobLocksNothing() {
        var match = spine();
        guards(match).forEach(LockedDoorsTest::kill);
        EnemySpawner.spawn(match.world(), Enemies.ORC, 8, 3);
        match.tick(Network.TICK);
        assertFalse(shut(match, 2));
    }

    @Test
    void aRoomRebuiltFromWhatWasKeptLocksTheSame() {
        var match = spine();
        kill(guards(match).getFirst());
        match.tick(Network.TICK);
        match.capture();
        var rebuilt = spine();
        assertEquals(1, guards(rebuilt).size());
        assertTrue(shut(rebuilt, 2));
        kill(guards(rebuilt).getFirst());
        rebuilt.tick(Network.TICK);
        rebuilt.capture();
        var cleared = spine();
        assertFalse(shut(cleared, 2), "the mob still alive, far off, is no guard though the nearest ones are gone");
        assertEquals(1, mobs(cleared, 10, 30).size());
    }

    @Test
    void aPlayerWhoRejoinsOrIsRevivedFindsTheDoorStillShut() {
        var match = spine();
        // The orcs get over the wall in the time a revive takes, and a hit would start the revive over.
        mobs(match, 0, 30).forEach(mob -> mob.removeComponent(StrikeComponent.class));
        join(match, FRIEND);
        var friend = match.leave(FRIEND).orElseThrow();
        match.tick(Network.TICK);
        match.enter(FRIEND, friend);
        match.tick(Network.TICK);
        assertTrue(shut(match, 2));

        kill(friend.hero);
        for (int i = 0; i < 5 * Network.TICK_RATE; i++) match.tick(Network.TICK);
        var grave = new int[]{-1};
        for (var snapshot : snapshots(ME))
            for (var e : snapshot.entities) if (e.kind == NetKind.GRAVE) grave[0] = e.id;
        var input = new Protocol.Input();
        input.held = grave[0];
        Asks.input(match, ME, input);
        for (int i = 0; i < 6 * Network.TICK_RATE; i++) match.tick(Network.TICK);
        assertFalse(friend.dead(), "revived in the shut room");
        assertTrue(shut(match, 2));
    }
}
