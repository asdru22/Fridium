package io.github.asdru22.fridium.client.discovery;

import io.github.asdru22.fridium.net.Protocol;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.*;

class GameFinderTest {
    private static final InetAddress HERE = InetAddress.getLoopbackAddress();
    private static final InetAddress BOB = address("100.64.0.2"), CAT = address("100.64.0.3");

    private final Map<InetAddress, Protocol.GameInfo> hosted = new ConcurrentHashMap<>();
    private volatile TailscaleStatus status = new TailscaleStatus(TailscaleStatus.State.ON, List.of(BOB, CAT));
    private final GameFinder finder = new GameFinder(() -> status, at -> Optional.ofNullable(hosted.get(at)));

    private static InetAddress address(String ip) {
        try {
            return InetAddress.getByName(ip);
        } catch (UnknownHostException e) {
            throw new IllegalArgumentException(e);
        }
    }

    private List<InetAddress> found() {
        return finder.games().stream().map(FoundGame::address).toList();
    }

    @AfterEach
    void dispose() {
        finder.dispose();
    }

    @Test
    void findsGamesOnTheNetworkAndForgetsThoseGone() throws InterruptedException {
        hosted.put(BOB, new Protocol.GameInfo());
        finder.search();
        assertEquals(List.of(BOB), found());
        assertEquals(TailscaleStatus.State.ON, finder.tailscale());

        hosted.put(HERE, new Protocol.GameInfo());
        finder.search();
        assertEquals(List.of(BOB, HERE), found(), "a new game goes under those already listed");

        hosted.remove(BOB);
        finder.search();
        assertEquals(List.of(HERE), found());
    }

    @Test
    void forgetsTheGamesOfANetworkItLeft() throws InterruptedException {
        hosted.put(BOB, new Protocol.GameInfo());
        hosted.put(HERE, new Protocol.GameInfo());
        finder.search();
        status = TailscaleStatus.OFF;
        finder.search();
        assertEquals(List.of(HERE), found());
        assertEquals(TailscaleStatus.State.OFF, finder.tailscale());
    }
}
