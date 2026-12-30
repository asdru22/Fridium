package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.client.GameClient;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.props.Props;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.net.SentProps;
import io.github.asdru22.fridium.net.WireVersion;
import io.github.asdru22.fridium.net.kryo.KryoAcceptor;
import io.github.asdru22.fridium.net.kryo.KryoConnector;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.server.route.RoomCatalog;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Two players after the end of their game, over real connections on this computer: they play again only together.
 */
@Timeout(60)
class PlayAgainTest {
    private final GameServer server = GameServer.fresh(List.of(new KryoAcceptor()), Level.testRoom(), null, 2, null,
        new RoomCatalog(List.of(request -> Optional.empty())), null);
    private final List<GameClient> clients = new ArrayList<>();
    private GameClient ann, bob;

    /**
     * Plays until both heroes are dead. Only the host may use commands, so ann, dead, leaves and comes back, which
     * makes bob the host.
     */
    @BeforeEach
    void playUntilTheEnd() throws Exception {
        server.start();
        ann = joined("ann");
        next(ann, Protocol.RoomState.class, room -> true);
        bob = joined("bob");
        start(ann, bob);
        die(ann);
        // Its grave stands once the body is gone: from then on it stays dead when its player leaves.
        next(ann, Protocol.Snapshot.class,
            snapshot -> Stream.of(snapshot.entities).anyMatch(entity -> SentProps.is(entity, Props.GRAVE)));
        ann.dispose();
        next(bob, Protocol.RoomState.class, room -> room.names.length == 1);
        ann = joined("ann");
        next(bob, Protocol.RoomState.class, room -> room.names.length == 2);
        die(bob);
        for (var client : List.of(ann, bob)) {
            next(client, Protocol.GameSummary.class, summary -> summary.players.length == 2);
            var room = next(client, Protocol.RoomState.class, state -> true);
            assertTrue(room.started);
            assertEquals(0, room.again);
        }
    }

    @AfterEach
    void stop() {
        clients.forEach(GameClient::dispose);
        server.dispose();
    }

    private GameClient joined(String name) throws IOException {
        var client = new GameClient(new KryoConnector());
        clients.add(client);
        client.connect();
        var join = new Protocol.Join();
        // The same each time, so that who comes back is known.
        join.device = UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8)).toString();
        join.name = name;
        join.version = WireVersion.CURRENT;
        client.send(join);
        return client;
    }

    /**
     * Both pick a hero and {@code host} starts, until both have their hero in the level.
     */
    private static void start(GameClient host, GameClient guest) throws InterruptedException {
        pick(host, HeroClass.PALADIN);
        pick(guest, HeroClass.ARCHER);
        next(host, Protocol.RoomState.class, room -> room.ready && room.names.length == 2);
        host.send(new Protocol.StartMatch());
        for (var client : List.of(host, guest)) next(client, Protocol.Welcome.class, welcome -> true);
    }

    private static void pick(GameClient client, HeroClass hero) {
        var pick = new Protocol.PickHero();
        pick.hero = hero;
        client.send(pick);
    }

    /**
     * Kills the hero of {@code host}.
     */
    private static void die(GameClient host) throws InterruptedException {
        var command = new Protocol.Command();
        command.line = "/health kill";
        host.send(command);
        assertFalse(next(host, Protocol.CommandReply.class, reply -> true).failed);
    }

    /**
     * The next message of {@code type} that is as {@code wanted}, skipping others.
     */
    private static <T> T next(GameClient client, Class<T> type, Predicate<T> wanted) throws InterruptedException {
        for (int i = 0; i < 1000; i++) {
            for (Object m; (m = client.poll()) != null; )
                if (type.isInstance(m) && wanted.test(type.cast(m))) return type.cast(m);
            Thread.sleep(10);
        }
        return fail("No such " + type.getSimpleName());
    }

    @Test
    void onceBothAskedTheyPickNewHeroesAndPlay() throws InterruptedException {
        ann.send(new Protocol.PlayAgain());
        for (var client : List.of(ann, bob)) {
            var room = next(client, Protocol.RoomState.class, state -> true);
            assertEquals(1, room.again);
            assertTrue(room.started, "bob has not asked");
        }
        bob.send(new Protocol.PlayAgain());
        for (var client : List.of(ann, bob)) {
            var room = next(client, Protocol.RoomState.class, state -> true);
            assertFalse(room.started);
            assertArrayEquals(new HeroClass[2], room.heroes);
            assertEquals(0, room.away.length);
            assertEquals(0, room.again);
        }
        start(bob, ann);
        next(ann, Protocol.Snapshot.class, snapshot -> true);
    }

    @Test
    void whoLeavesIsNotWaitedFor() throws InterruptedException {
        ann.send(new Protocol.PlayAgain());
        next(ann, Protocol.RoomState.class, room -> room.again == 1);
        bob.dispose();
        var room = next(ann, Protocol.RoomState.class, state -> true);
        assertFalse(room.started);
        assertArrayEquals(new String[]{"ann"}, room.names);
    }
}
