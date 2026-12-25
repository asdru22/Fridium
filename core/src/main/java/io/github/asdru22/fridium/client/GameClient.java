package io.github.asdru22.fridium.client;

import com.badlogic.gdx.utils.Disposable;
import com.esotericsoftware.kryonet.Client;
import com.esotericsoftware.kryonet.Connection;
import com.esotericsoftware.kryonet.FrameworkMessage;
import com.esotericsoftware.kryonet.Listener;
import io.github.asdru22.fridium.net.Network;

import java.io.IOException;
import java.net.InetAddress;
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
    private final InetAddress host;
    private volatile boolean connected;

    /**
     * A connection to the game hosted at {@code host}, not made until {@link #connect}.
     */
    public GameClient(InetAddress host) {
        this.host = host;
    }

    /**
     * Connects to the host, waiting at most {@link Network#CONNECT_TIMEOUT} ms.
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
            client.connect(Network.CONNECT_TIMEOUT, host, Network.PORT);
        } catch (IOException e) {
            connected = false;
            client.stop();
            throw e;
        }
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
     * Ticks to draw behind the newest snapshot, by how evenly they come from this host.
     */
    public float interpolationDelay() {
        return host.isLoopbackAddress() ? Network.LOCAL_DELAY : Network.REMOTE_DELAY;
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
