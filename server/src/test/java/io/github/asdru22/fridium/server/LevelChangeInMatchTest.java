package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.level.SpawnMarkerComponent;
import io.github.asdru22.fridium.components.level.TombstoneComponent;
import io.github.asdru22.fridium.components.net.NetKind;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.decos.Decos;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.LevelFormat;
import io.github.asdru22.fridium.content.level.TileChange;
import io.github.asdru22.fridium.content.npcs.Npcs;
import io.github.asdru22.fridium.content.route.RoomId;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.net.RecordingOutbox;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.server.route.BuiltRoom;
import io.github.asdru22.fridium.server.route.Content;
import io.github.asdru22.fridium.server.route.RoomCatalog;
import io.github.asdru22.fridium.server.save.GameSave;
import io.github.asdru22.fridium.server.save.MemorySaveStore;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

/**
 * A level that changes while the party plays it: what its players are sent, and what stays of it on the map, in a kept
 * match, for who rejoins and in the save.
 */
class LevelChangeInMatchTest {
    private static final int ANN = 1, BOB = 2;
    private static final RoomId CAVE = RoomId.spine(1);
    private final RecordingOutbox outbox = new RecordingOutbox(ANN, BOB);
    private final MemorySaveStore store = new MemorySaveStore();
    /**
     * A room with a hill two blocks high at (4, 1) and one at (6, 1).
     */
    private final Level map = Level.parse("##########", "#PP.2.2.D#", "##########");
    private final String mapBefore = LevelFormat.writeCompact(map);

    private static TileChange fall(int f) {
        return new TileChange(f, 1, Blocks.stack(Blocks.GRASS), null);
    }

    private Party seated(Party party, Room room, int... connections) {
        for (int c : connections) {
            assertTrue(room.join(c, "pc" + c, "p" + c).isEmpty());
            if (room.hero(c) == null) room.pick(c, HeroClass.values()[c]);
        }
        assertTrue(room.start(connections[0]));
        for (int c : connections) party.bind(c);
        return party;
    }

    private Party fresh(int... connections) {
        var room = new Room(2);
        return seated(Party.fresh(room, null, store, "game", 7, () -> 1000), room, connections);
    }

    private Party reloaded(Party party, int... connections) {
        party.save();
        var room = new Room(2);
        return seated(Party.restore(room, store, store.load("game"), () -> 1000), room, connections);
    }

    private Match match(Party party) {
        return new Match(Place.room(CAVE, map, party.route(CAVE.depth())), party.levelState(CAVE), PartySize.SOLO,
            outbox, new SplittableRandom(1), party.record());
    }

    private Match entered(Party party, int... connections) {
        var match = match(party);
        for (int c : connections) match.enter(c, party.players().get(c));
        return match;
    }

    private Level sentTo(int connection) {
        return LevelFormat.read(outbox.to(connection, Protocol.LevelData.class).getLast().json);
    }

    @Test
    void everyPlayerIsToldBeforeTheSnapshotOfItsTick() {
        var match = entered(fresh(ANN, BOB), ANN, BOB);
        outbox.clear();
        assertTrue(match.changer().change(match.world(), fall(6)));
        match.tick(Network.TICK);
        for (int c : new int[]{ANN, BOB}) {
            var kinds = outbox.kindsTo(c);
            assertEquals(1, outbox.to(c, Protocol.TileChanged.class).size());
            assertTrue(kinds.indexOf(Protocol.TileChanged.class) < kinds.indexOf(Protocol.Snapshot.class));
            assertEquals(outbox.to(c, Protocol.Snapshot.class).getFirst().tick,
                outbox.to(c, Protocol.TileChanged.class).getFirst().tick);
            assertEquals(fall(6), TileChange.of(outbox.to(c, Protocol.TileChanged.class).getFirst()));
        }
    }

    @Test
    void aRefusedChangeIsNeitherSentNorKept() {
        var party = fresh(ANN);
        var match = entered(party, ANN);
        outbox.clear();
        var ann = party.players().get(ANN).hero.getComponent(TransformComponent.class).orElseThrow().pos;
        assertFalse(match.changer().change(match.world(), new TileChange(Math.round(ann.x), Math.round(ann.y),
            Blocks.stack(Blocks.GRASS, Blocks.BARRIER), null)), "would trap her");
        assertTrue(match.changer().change(match.world(), fall(4)));
        assertFalse(match.changer().change(match.world(), fall(4)), "the second time it is so already");
        assertEquals(1, outbox.to(ANN, Protocol.TileChanged.class).size());
        assertEquals(1, party.levelState(CAVE).toSave(CAVE).changes.length);
    }

    /**
     * The level a rejoining player is sent has the change in it, so the change is not sent again.
     */
    @Test
    void whoRejoinsGetsTheLevelAsItIs() {
        var party = fresh(ANN, BOB);
        var match = entered(party, ANN, BOB);
        match.changer().change(match.world(), fall(4));
        match.leave(BOB);
        outbox.clear();
        match.enter(BOB, party.players().get(BOB));
        match.tick(Network.TICK);
        assertTrue(outbox.to(BOB, Protocol.TileChanged.class).isEmpty());
        assertEquals(LevelFormat.writeCompact(match.level()), LevelFormat.writeCompact(sentTo(BOB)));
        assertEquals(1, sentTo(BOB).top(4, 1));

        match.changer().change(match.world(), fall(6));
        assertEquals(List.of(fall(6)),
            outbox.to(BOB, Protocol.TileChanged.class).stream().map(TileChange::of).toList(), "later ones follow");
    }

    @Test
    void theMapStaysAndANewMatchReplaysWhatWasKept() {
        var party = fresh(ANN);
        var match = entered(party, ANN);
        match.changer().change(match.world(), fall(4));
        var deco = Decos.all().iterator().next();
        match.changer().change(match.world(), new TileChange(6, 1, Blocks.stack(Blocks.DIRT, Blocks.HALF_GRASS), null));
        match.changer().change(match.world(), new TileChange(6, 1, Blocks.stack(Blocks.GRASS), deco));
        var changed = LevelFormat.writeCompact(match.level());
        assertEquals(mapBefore, LevelFormat.writeCompact(map));

        assertEquals(mapBefore, LevelFormat.writeCompact(match(fresh(ANN)).level()), "another game starts unchanged");
        assertEquals(changed, LevelFormat.writeCompact(match(party).level()));
        outbox.clear();
        var back = reloaded(party, ANN);
        assertEquals(changed, LevelFormat.writeCompact(entered(back, ANN).level()));
        assertEquals(changed, LevelFormat.writeCompact(sentTo(ANN)));
        assertTrue(outbox.to(ANN, Protocol.TileChanged.class).isEmpty(), "in the level it was sent already");
        assertEquals(2, store.load("game").rooms[0].changes.length, "each tile once, as it was last");
        assertEquals(mapBefore, LevelFormat.writeCompact(map));
    }

    @Test
    void aSaveNamingAnUnknownBlockIsRefused() {
        var party = fresh(ANN);
        party.levelState(CAVE).change(fall(4));
        party.save();
        var save = store.load("game");
        save.rooms[0].changes[0].blocks = "no_such_block";
        assertThrows(IllegalArgumentException.class, () -> Party.restore(new Room(2), store, save, () -> 1000));
    }

    @Test
    void aSaveKeepsWhatAChangeNames() {
        var state = new LevelState(7);
        var change = new TileChange(3, 1, Blocks.stack(Blocks.DIRT, Blocks.AIR, Blocks.GRASS),
            Decos.all().iterator().next());
        state.change(change);
        var saved = state.toSave(CAVE);
        assertEquals(15, GameSave.VERSION);
        assertEquals("dirt air grass", saved.changes[0].blocks);
        assertEquals(change.deco().id(), saved.changes[0].deco);
        var level = map.copy();
        LevelState.restore(7, saved).applyChanges(level);
        assertFalse(level.differs(change));
    }

    private static void kill(Player player) {
        player.hero.getComponent(HealthComponent.class).orElseThrow().hurt(Double.MAX_VALUE);
    }

    /**
     * A hero dies on a hill, which then sinks: its grave comes down with it, and so does the hero revived there.
     */
    @Test
    void aGraveOnASinkingHillComesDownAndItsHeroRisesOnTheFloor() {
        var party = fresh(ANN, BOB);
        var match = entered(party, ANN, BOB);
        var ann = party.players().get(ANN);
        ann.hero.getComponent(TransformComponent.class).orElseThrow().pos.set(4, 1, 3);
        kill(ann);
        for (int i = 0; i < 10 * Network.TICK_RATE
            && match.world().first(TombstoneComponent.class).isEmpty(); i++) match.tick(Network.TICK);
        var grave = match.world().first(TombstoneComponent.class).orElseThrow();
        var at = grave.getComponent(TransformComponent.class).orElseThrow().pos;
        assertEquals(3, at.z);
        match.changer().change(match.world(), fall(4));
        assertEquals(1, at.z);

        party.players().get(BOB).hero.getComponent(TransformComponent.class).orElseThrow().pos.set(3, 1, 1);
        outbox.clear();
        for (int i = 0; i < Network.SNAPSHOT_EVERY; i++) match.tick(Network.TICK);
        var hold = new Protocol.Input();
        hold.held = Arrays.stream(outbox.to(BOB, Protocol.Snapshot.class).getLast().entities)
            .filter(e -> e.kind == NetKind.GRAVE).findFirst().orElseThrow().id;
        Asks.input(match, BOB, hold);
        for (int i = 0; i < 6 * Network.TICK_RATE && ann.dead(); i++) match.tick(Network.TICK);
        assertFalse(ann.dead());
        assertEquals(1, ann.hero.getComponent(TransformComponent.class).orElseThrow().pos.z, 1e-3f);
    }

    /**
     * The party walks out of a room and back: its match is kept, already changed, and changes no more.
     */
    @Test
    void aPartyThatComesBackFindsItsKeptMatchChangedOnce() {
        // Spine: door out at 1, into the branch at 3, a hill at 5. Branch: the way back at 2.
        var rooms = new RoomCatalog(List.of(request -> {
            boolean spine = request.room().spine();
            var row = new StringBuilder(spine ? "#DPD.2" : "#PD..");
            long doors = request.exits().stream().filter(e -> e.way().opens).count() - (spine ? 2 : 1);
            for (long i = 0; i < doors; i++) row.append(".D");
            row.append(".".repeat(16));
            if (request.contents().has(Content.FIGHT)) row.append('O');
            if (request.contents().has(Content.LOOT)) row.append('C');
            row.append('#');
            var wall = "#".repeat(row.length());
            var level = Level.parse(wall, row.toString(), wall);
            if (request.contents().has(Content.MERCHANT)) level = MatchesTest.withNpc(level, Npcs.MERCHANT);
            if (request.contents().has(Content.BLACKSMITH)) level = MatchesTest.withNpc(level, Npcs.BLACKSMITH);
            if (request.contents().has(Content.ENCHANTER)) level = MatchesTest.withNpc(level, Npcs.ENCHANTER);
            if (request.contents().has(Content.DRUID)) level = MatchesTest.withNpc(level, Npcs.DRUID);
            return Optional.of(new BuiltRoom(level, "test"));
        }));
        var party = fresh(ANN);
        var matches = new Matches(outbox, party, Level.parse("##########", "#PD......#", "##########"), "start", rooms,
            new SplittableRandom(1));
        matches.start();
        go(matches, party, 2);
        var cave = matches.match();
        assertEquals(CAVE, cave.room());
        assertTrue(cave.changer().change(cave.world(), fall(5)));
        go(matches, party, 3);
        assertNotSame(cave, matches.match());
        outbox.clear();
        go(matches, party, 2);
        assertSame(cave, matches.match());
        assertEquals(1, sentTo(ANN).top(5, 1));
        assertTrue(outbox.to(ANN, Protocol.TileChanged.class).isEmpty());
    }

    /**
     * Every mob of the room dies, as a fight shuts doors until then ({@link LockedDoorsTest}); then Ann stands beside
     * the door at column {@code f} and holds the button on it until the party moved.
     */
    private void go(Matches matches, Party party, int f) {
        var from = matches.match();
        from.world().each(SpawnMarkerComponent.class, HealthComponent.class,
            (mob, health) -> health.hurt(Double.MAX_VALUE));
        party.players().get(ANN).hero.getComponent(TransformComponent.class).orElseThrow().pos.set(f - 1, 1, 1);
        for (int i = 0; i < Network.SNAPSHOT_EVERY; i++) matches.tick(Network.TICK);
        var hold = new Protocol.Input();
        hold.held = Arrays.stream(outbox.to(ANN, Protocol.Snapshot.class).getLast().entities)
            .filter(e -> e.kind == NetKind.DOOR && Math.round(e.f) == f).findFirst().orElseThrow().id;
        Asks.input(matches, ANN, hold);
        for (int i = 0; i < 2 * Network.TICK_RATE && matches.match() == from; i++) matches.tick(Network.TICK);
        assertNotSame(from, matches.match(), "through the door at " + f);
    }
}
