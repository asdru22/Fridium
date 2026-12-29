package io.github.asdru22.fridium.net.kryo;

import com.esotericsoftware.kryonet.Connection;
import io.github.asdru22.fridium.net.Link;

/**
 * A {@link Link} over a KryoNet connection, TCP only.
 */
record KryoLink(Connection connection) implements Link {
    @Override
    public void send(Object message) {
        connection.sendTCP(message);
    }

    @Override
    public void close() {
        connection.close();
    }
}
