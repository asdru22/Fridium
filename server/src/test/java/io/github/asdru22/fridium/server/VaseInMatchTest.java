package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.inventory.CoinComponent;
import io.github.asdru22.fridium.components.net.ClientConnectionComponent;
import io.github.asdru22.fridium.components.net.NetKind;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.blocks.BlockDef;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.TileChange;
import io.github.asdru22.fridium.content.route.RoomId;
import io.github.asdru22.fridium.entities.EnemySpawner;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.net.RecordingOutbox;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.server.save.MemorySaveStore;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

/**
 * A vase and spikes in a whole match, with a paladin and an archer: what each player gets, and what stays of it.
 */
class VaseInMatchTest {
    private static final int ANN = 1, BOB = 2, VASE = 6, SPIKES = 12;
    private static final RoomId CAVE = RoomId.spine(1);
    private final RecordingOutbox outbox = new RecordingOutbox(ANN, BOB);
    private final MemorySaveStore store = new MemorySaveStore();
    private final Level map = map();

    /**
     * A corridor with a vase at {@link #VASE} and spikes at {@link #SPIKES}.
     */
    private static Level map() {
        var level = Level.parse("################", "#PP............#", "#.............D#", "################");
        put(level, VASE, Blocks.VASE);
        put(level, SPIKES, Blocks.SPIKES);
        return level;
    }

    private static void put(Level level, int f, BlockDef block) {
        level.change(new TileChange(f, 1, Blocks.stack(Blocks.GRASS, block)));
    }

    private static Party seated(Party party, Room room) {
        for (int c : new int[]{ANN, BOB}) {
            assertTrue(room.join(c, "pc" + c, "p" + c).isEmpty());
            if (room.hero(c) == null) room.pick(c, c == ANN ? HeroClass.PALADIN : HeroClass.ARCHER);
        }
        assertTrue(room.start(ANN));
        party.bind(ANN);
        party.bind(BOB);
        return party;
    }

    private Party fresh() {
        var room = new Room(2);
        return seated(Party.fresh(room, null, store, "game", 7, () -> 1000), room);
    }

    private Match entered(Party party) {
        var match = new Match(Place.room(CAVE, map, party.route(CAVE.depth())), party.levelState(CAVE), PartySize.SOLO,
            outbox, new SplittableRandom(1), party.record());
        match.enter(ANN, party.players().get(ANN));
        match.enter(BOB, party.players().get(BOB));
        return match;
    }

    private static void stand(Match match, int connection, float f) {
        match.world().eachEntity(ClientConnectionComponent.class, TransformComponent.class, (hero, c, t) -> {
            if (c.connectionId() == connection) t.pos.set(f, 1, Level.FLOOR_H);
        });
    }

    /**
     * {@code connection} attacks once, aiming at the vase, and what comes of it happens, for a second at most: before
     * anyone can pick coins up.
     */
    private static void attack(Match match, int connection) {
        var input = new Protocol.Input();
        input.aimF = VASE;
        input.aimG = 1;
        input.aimH = Level.FLOOR_H;
        input.attacks = 1;
        Asks.input(match, connection, input);
        boolean stood = stands(match);
        for (int i = 0; i < Network.TICK_RATE && stands(match) == stood; i++) match.tick(Network.TICK);
        match.tick(Network.TICK);
    }

    private static boolean stands(Match match) {
        return match.level().column(VASE, 1).contains(Blocks.VASE.state());
    }

    private static int piles(Match match) {
        int[] piles = {0};
        match.world().each(CoinComponent.class, coin -> piles[0]++);
        return piles[0];
    }

    private long pilesSeenBy(int connection) {
        return Arrays.stream(outbox.to(connection, Protocol.Snapshot.class).getLast().entities)
            .filter(e -> e.kind == NetKind.COIN).count();
    }

    @Test
    void aSwordBreaksItAndEveryPlayerFindsCoinsOfTheirOwn() {
        var match = entered(fresh());
        stand(match, ANN, VASE - 0.8f);
        outbox.clear();
        attack(match, ANN);
        assertFalse(stands(match));
        assertEquals(2, piles(match));
        match.world().each(CoinComponent.class, coin -> assertTrue(coin.amount >= 1 && coin.amount <= 3));
        for (int c : new int[]{ANN, BOB}) {
            assertEquals(1, pilesSeenBy(c));
            assertEquals(1, outbox.to(c, Protocol.TileChanged.class).size());
        }
        int before = piles(match);
        attack(match, ANN);
        assertTrue(piles(match) <= before, "nothing twice");
    }

    @Test
    void anArrowBreaksItButNoMobDoes() {
        var match = entered(fresh());
        stand(match, BOB, VASE + 2);
        stand(match, ANN, VASE + 3);
        EnemySpawner.spawn(match.world(), Enemies.ORC, VASE - 1, 1);
        for (int i = 0; i < 3 * Network.TICK_RATE; i++) match.tick(Network.TICK);
        assertTrue(stands(match));

        match = entered(fresh());
        stand(match, BOB, VASE - 3);
        attack(match, BOB);
        assertFalse(stands(match));
        assertEquals(2, piles(match));
    }

    @Test
    void itStaysBrokenAfterLeavingTheRoomAndInTheSave() {
        var party = fresh();
        var match = entered(party);
        stand(match, ANN, VASE - 0.8f);
        attack(match, ANN);
        assertFalse(stands(match));
        assertFalse(stands(entered(party)), "the room again");

        party.save();
        var room = new Room(2);
        var back = entered(seated(Party.restore(room, store, store.load("game"), () -> 1000), room));
        assertFalse(stands(back));
        int left = piles(back);
        stand(back, ANN, VASE - 0.8f);
        attack(back, ANN);
        assertTrue(piles(back) <= left, "no new coins");
    }

    /**
     * What spikes kill drops what it always does, though nobody dealt the last blow.
     */
    @Test
    void spikesHurtHeroesAndKillMobsThatStillDropCoins() {
        var match = entered(fresh());
        stand(match, BOB, SPIKES);
        var mob = EnemySpawner.spawn(match.world(), Enemies.ORC, SPIKES - 1, 1);
        var orc = mob.getComponent(HealthComponent.class).orElseThrow();
        orc.set(1);
        var hero = match.world().find(ClientConnectionComponent.class, TransformComponent.class,
            (e, c, t) -> c.connectionId() == BOB).orElseThrow();
        var health = hero.getComponent(HealthComponent.class).orElseThrow();
        for (int i = 0; i < 3 * Network.TICK_RATE - 1 && !orc.isDead(); i++) {
            // Held there: it would walk up to the hero.
            mob.getComponent(TransformComponent.class).ifPresent(t -> t.pos.set(SPIKES, 1, Level.FLOOR_H));
            hero.getComponent(TransformComponent.class).orElseThrow().pos.set(SPIKES, 1, Level.FLOOR_H);
            health.set(health.max());
            match.tick(Network.TICK);
        }
        assertTrue(orc.isDead());
        match.tick(Network.TICK);
        assertEquals(2, piles(match));
    }

    @Test
    void spikesHurtAHeroInAMatch() {
        var match = entered(fresh());
        stand(match, BOB, SPIKES);
        var health = match.world().find(ClientConnectionComponent.class, HealthComponent.class,
            (e, c, h) -> c.connectionId() == BOB).orElseThrow().getComponent(HealthComponent.class).orElseThrow();
        for (int i = 0; i < 2 * Network.TICK_RATE; i++) match.tick(Network.TICK);
        assertEquals(health.max(), health.current(), "hidden");
        for (int i = 0; i < Network.TICK_RATE - 1; i++) match.tick(Network.TICK);
        assertEquals(0.9 * health.max(), health.current(), 0.02 * health.max());
    }
}
