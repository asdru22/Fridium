package io.github.asdru22.fridium.client;

import com.badlogic.gdx.utils.Disposable;
import com.esotericsoftware.kryonet.Client;
import com.esotericsoftware.kryonet.Connection;
import com.esotericsoftware.kryonet.FrameworkMessage;
import com.esotericsoftware.kryonet.Listener;
import io.github.asdru22.fridium.net.Network;

import java.io.IOException;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * A player's connection to a {@link io.github.asdru22.fridium.server.GameServer}. Messages arrive on KryoNet's thread
 * and wait in a queue until the render thread takes them with {@link #poll}, so the client's world is only touched on
 * the render thread.
 */
public final class GameClient implements Disposable {
    private final Client client = new Client(Network.WRITE_BUFFER, Network.OBJECT_BUFFER);
    private final Queue<Object> inbox = new ConcurrentLinkedQueue<>();
    private volatile boolean connected;

    /**
     * Connects to the host on localhost, waiting at most {@link Network#CONNECT_TIMEOUT} ms.
     */
    public void connect() throws IOException {
        Network.register(client.getKryo());
        client.addListener(new Listener() {
            @Override
            public void disconnected(Connection connection) {
                connected = false;
            }

            @Override
            public void received(Connection connection, Object message) {
                // Keep-alives and other KryoNet internals are not game messages.
                if (!(message instanceof FrameworkMessage)) inbox.add(message);
            }
        });
        client.start();
        connected = true;
        try {
            client.connect(Network.CONNECT_TIMEOUT, Network.HOST, Network.PORT);
        } catch (IOException e) {
            connected = false;
            client.stop();
            throw e;
        }
    }

    /**
     * Waits at most {@link Network#CONNECT_TIMEOUT} ms for the first message, which must be a {@code type}, and takes
     * it, for what the server sends before anything else.
     *
     * @throws IOException if none came in time, the connection was lost, or another message came first
     */
    public <T> T await(Class<T> type) throws IOException {
        long end = System.nanoTime() + Network.CONNECT_TIMEOUT * 1_000_000L;
        while (inbox.isEmpty()) {
            if (!connected || System.nanoTime() > end) throw new IOException("No " + type.getSimpleName() + " from host");
            try {
                Thread.sleep(5);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("Interrupted waiting for host", e);
            }
        }
        var message = inbox.poll();
        if (!type.isInstance(message))
            throw new IOException("Expected " + type.getSimpleName() + " from host, got " + message.getClass().getSimpleName());
        return type.cast(message);
    }

    /**
     * The oldest message not yet taken, or null when there is none.
     */
    public Object poll() {
        return inbox.poll();
    }

    public void send(Object message) {
        if (connected) client.sendTCP(message);
    }

    /**
     * False once the server closed the connection or it was lost.
     */
    public boolean connected() {
        return connected;
    }

    @Override
    public void dispose() {
        connected = false;
        client.stop();
    }
}
