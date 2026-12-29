package io.github.asdru22.fridium.net.rtc;

import io.github.asdru22.fridium.client.GameClient;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.net.JoinFailure;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.net.WireVersion;
import io.github.asdru22.fridium.net.kryo.KryoAcceptor;
import io.github.asdru22.fridium.net.kryo.KryoConnector;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.server.GameServer;
import io.github.asdru22.fridium.server.route.RoomCatalog;
import io.github.asdru22.fridium.strings.Txt;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Real WebRTC connections inside this process, made through a stand-in for the matchmaker: the host plays over the
 * loopback connection, its friends join by code.
 */
@Timeout(60)
class RtcJoinTest {
    private final FakeMatchmaker matchmaker = new FakeMatchmaker();
    private final RtcAcceptor online = new RtcAcceptor(matchmaker.address());
    private final GameServer server = GameServer.fresh(List.of(new KryoAcceptor(), online), Level.testRoom(), null, 3,
        null, new RoomCatalog(List.of(request -> Optional.empty())), null);
    private final List<GameClient> clients = new ArrayList<>();

    RtcJoinTest() throws IOException {
    }

    @BeforeEach
    void start() throws IOException {
        server.start();
        until(() -> online.invite().code() != null);
    }

    @AfterEach
    void stop() throws IOException {
        clients.forEach(GameClient::dispose);
        server.dispose();
        matchmaker.close();
    }

    private static void until(BooleanSupplier condition) {
        for (int i = 0; i < 1500; i++) {
            if (condition.getAsBoolean()) return;
            pause();
        }
        fail("Took too long");
    }

    private static void pause() {
        try {
            Thread.sleep(10);
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }

    private GameClient friend() throws IOException {
        return seated(new GameClient(new RtcConnector(matchmaker.address(), FakeMatchmaker.CODE)), "bob");
    }

    private GameClient seated(GameClient client, String name) throws IOException {
        clients.add(client);
        client.connect();
        var join = new Protocol.Join();
        join.device = name + "-pc";
        join.name = name;
        join.version = WireVersion.CURRENT;
        client.send(join);
        next(client, Protocol.RoomState.class);
        return client;
    }

    /**
     * The next message of {@code type}, skipping others.
     */
    private static <T> T next(GameClient client, Class<T> type) {
        for (int i = 0; i < 1000; i++) {
            for (Object message; (message = client.poll()) != null; ) if (type.isInstance(message)) return type.cast(message);
            pause();
        }
        return fail("No " + type.getSimpleName());
    }

    @Test
    void aFriendJoinsByCodeAndPlays() throws IOException {
        var ann = seated(new GameClient(new KryoConnector()), "ann");
        var bob = friend();
        assertEquals(Network.REMOTE_DELAY, bob.interpolationDelay());

        for (var client : clients) {
            var pick = new Protocol.PickHero();
            pick.hero = HeroClass.values()[clients.indexOf(client)];
            client.send(pick);
        }
        until(() -> {
            // Ignored until both have a hero, whose messages take different ways.
            ann.send(new Protocol.StartMatch());
            for (int i = 0; i < 10; i++) pause();
            return bob.poll() instanceof Protocol.LevelData;
        });
        // Only once its level and hero are known.
        next(bob, Protocol.Welcome.class);
        int last = next(bob, Protocol.Snapshot.class).tick;
        for (int i = 0; i < 20; i++) {
            int tick = next(bob, Protocol.Snapshot.class).tick;
            assertTrue(tick > last, "snapshots only move on");
            last = tick;
        }
    }

    @Test
    void theHostSeesAFriendLeaveAndTheCodeWorksAgain() throws IOException {
        var ann = seated(new GameClient(new KryoConnector()), "ann");
        for (int i = 0; i < 2; i++) {
            var bob = friend();
            until(() -> next(ann, Protocol.RoomState.class).names.length == 2);
            bob.dispose();
            until(() -> next(ann, Protocol.RoomState.class).names.length == 1);
        }
    }

    @Test
    void aFriendHearsTheHostClose() throws IOException {
        var bob = friend();
        assertTrue(bob.connected());
        server.dispose();
        until(() -> !bob.connected());
    }

    @Test
    void theHostKeepsItsCodeAfterLosingTheMatchmaker() throws IOException {
        var bob = friend();
        var key = matchmaker.hostKey;
        assertEquals("", matchmaker.hostCode);
        matchmaker.loseHost();
        until(() -> online.invite().problem() == Txt.ROOM_CODE_UNREACHABLE);
        assertTrue(bob.connected(), "who is in the game does not need the matchmaker");
        until(() -> online.invite().code() != null);
        assertEquals(key, matchmaker.hostKey);
        assertEquals(FakeMatchmaker.CODE, matchmaker.hostCode);
        assertTrue(bob.connected());
    }

    @Test
    void eachFailureHasItsReason() throws IOException {
        var reasons = List.of(
            refusal(matchmaker.address(), "XXXXX"),
            refusal(matchmaker.address(), "AAAAA"),
            refusal(matchmaker.address(), "CCCCC"),
            refusal(matchmaker.address(), "DDDDD"),
            refusal(new Matchmaker("http://localhost:1"), FakeMatchmaker.CODE));
        assertEquals(List.of(Txt.JOIN_NO_ROOM, Txt.JOIN_TOO_MANY_TRIES, Txt.JOIN_BUSY, Txt.JOIN_NO_MATCHMAKER,
            Txt.JOIN_NO_MATCHMAKER), reasons);
    }

    private static Txt refusal(Matchmaker matchmaker, String code) {
        var client = new GameClient(new RtcConnector(matchmaker, code));
        var reason = assertThrows(JoinFailure.class, client::connect).reason();
        assertFalse(client.connected());
        client.dispose();
        return reason;
    }
}
