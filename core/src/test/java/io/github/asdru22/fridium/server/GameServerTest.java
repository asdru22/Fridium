package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.client.GameClient;
import io.github.asdru22.fridium.client.discovery.KryoGameProbe;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.net.WireVersion;
import io.github.asdru22.fridium.server.route.RoomCatalog;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetAddress;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The server over a real connection on this computer: finding a game, and joining it. For one player, so running the
 * tests never opens the port to other computers.
 */
class GameServerTest {
    private static final InetAddress HERE = InetAddress.getLoopbackAddress();
    private final GameServer server = GameServer.fresh(Level.testRoom(), null, 1, null,
        new RoomCatalog(List.of(request -> Optional.empty())), null);
    private final GameClient client = new GameClient(HERE);

    @BeforeEach
    void start() throws IOException {
        server.start();
        client.connect();
    }

    @AfterEach
    void stop() {
        client.dispose();
        server.dispose();
    }

    private Object join(int version) throws InterruptedException {
        var join = new Protocol.Join();
        join.device = "ann-pc";
        join.name = "ann";
        join.version = version;
        client.send(join);
        Object answer = null;
        for (int i = 0; i < 200 && answer == null; i++) {
            Thread.sleep(10);
            answer = client.poll();
        }
        return answer;
    }

    @Test
    void aSeatedHostsGameIsFoundWithoutTakingASeat() throws InterruptedException {
        assertInstanceOf(Protocol.RoomState.class, join(WireVersion.CURRENT));
        for (int i = 0; i < 2; i++) {
            var info = new KryoGameProbe().ask(HERE).orElseThrow();
            assertEquals("ann", info.host);
            assertEquals(1, info.players);
            assertEquals(1, info.capacity);
            assertEquals(WireVersion.CURRENT, info.version);
        }
    }

    @Test
    void anotherVersionIsRefused() throws InterruptedException {
        assertInstanceOf(Protocol.Refused.class, join(WireVersion.CURRENT + 1));
    }
}
