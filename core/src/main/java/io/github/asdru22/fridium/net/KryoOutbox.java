package io.github.asdru22.fridium.net;

import com.esotericsoftware.kryonet.Connection;
import com.esotericsoftware.kryonet.Server;

/**
 * An {@link Outbox} sending over a KryoNet {@link Server}, TCP only.
 */
public final class KryoOutbox implements Outbox {
    private final Server server;

    public KryoOutbox(Server server) {
        this.server = server;
    }

    @Override
    public void toOne(int connection, Object message) {
        server.sendToTCP(connection, message);
    }

    @Override
    public void toAll(Object message) {
        server.sendToAllTCP(message);
    }

    @Override
    public int[] connections() {
        return server.getConnections().stream().mapToInt(Connection::getID).toArray();
    }
}
