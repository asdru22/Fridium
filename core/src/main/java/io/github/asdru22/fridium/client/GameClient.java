package io.github.asdru22.fridium.client;

import com.badlogic.gdx.utils.Disposable;
import io.github.asdru22.fridium.net.Connector;
import io.github.asdru22.fridium.net.Link;
import io.github.asdru22.fridium.net.LinkListener;

import java.io.IOException;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * A player's connection to a {@link io.github.asdru22.fridium.server.GameServer}. Messages arrive on threads of the
 * network and wait in a queue until the render thread takes them with {@link #poll}, so the client's world is only
 * touched on the render thread.
 */
public final class GameClient implements Disposable {
    private final Connector connector;
    private final Queue<Object> inbox = new ConcurrentLinkedQueue<>();
    /**
     * Null until {@link #connect}.
     */
    private volatile Link link;
    private volatile boolean connected;

    /**
     * A connection to the game {@code connector} reaches, not made until {@link #connect}.
     */
    public GameClient(Connector connector) {
        this.connector = connector;
    }

    /**
     * Connects to the host, waiting until that worked or failed.
     */
    public void connect() throws IOException {
        // Before connecting, as the connection may be lost again by the time it is returned.
        connected = true;
        try {
            link = connector.connect(new LinkListener() {
                @Override
                public void received(Object message) {
                    inbox.add(message);
                }

                @Override
                public void closed() {
                    connected = false;
                }
            });
        } catch (IOException e) {
            connected = false;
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
        if (connected) link.send(message);
    }

    /**
     * Ticks to draw behind the newest snapshot, by how evenly they come from this host.
     */
    public float interpolationDelay() {
        return connector.interpolationDelay();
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
        if (link != null) link.close();
    }
}
