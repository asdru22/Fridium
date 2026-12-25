package io.github.asdru22.fridium.client.discovery;

import com.esotericsoftware.kryonet.Client;
import com.esotericsoftware.kryonet.Connection;
import com.esotericsoftware.kryonet.Listener;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.net.Protocol;

import java.io.IOException;
import java.net.InetAddress;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * A {@link GameProbe} that connects to the game's port, sends a {@link Protocol.Probe} and hangs up once answered. It
 * never takes a seat.
 */
public final class KryoGameProbe implements GameProbe {
    /**
     * Milliseconds to connect, and again to be answered. Enough for Tailscale to find its way to a computer it has not
     * talked to lately.
     */
    private static final int TIMEOUT = 2000;
    /**
     * Bytes; only a {@link Protocol.GameInfo} has to fit.
     */
    private static final int BUFFER = 4 * 1024;

    @Override
    public Optional<Protocol.GameInfo> ask(InetAddress address) {
        var client = new Client(BUFFER, BUFFER);
        Network.register(client.getKryo());
        var answer = new CompletableFuture<Protocol.GameInfo>();
        client.addListener(new Listener() {
            @Override
            public void received(Connection connection, Object message) {
                if (message instanceof Protocol.GameInfo info) answer.complete(info);
            }

            @Override
            public void disconnected(Connection connection) {
                answer.complete(null);
            }
        });
        client.start();
        try {
            client.connect(TIMEOUT, address, Network.PORT);
            client.sendTCP(new Protocol.Probe());
            return Optional.ofNullable(answer.get(TIMEOUT, TimeUnit.MILLISECONDS));
        } catch (IOException | ExecutionException | TimeoutException e) {
            // Most computers host nothing: not worth a log line each time.
            return Optional.empty();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        } finally {
            close(client);
        }
    }

    /**
     * Stops {@code client} and frees its selector, which {@link Client#stop} alone leaves open: a search makes many
     * clients. Its thread must have ended first, as it still uses the selector.
     */
    private static void close(Client client) {
        client.stop();
        // An interrupted search still cleans up; the thread ends at once.
        boolean interrupted = Thread.interrupted();
        try {
            client.getUpdateThread().join(TIMEOUT);
            client.dispose();
        } catch (InterruptedException e) {
            interrupted = true;
        } catch (IOException e) {
            // Nothing is left to close.
        }
        if (interrupted) Thread.currentThread().interrupt();
    }
}
