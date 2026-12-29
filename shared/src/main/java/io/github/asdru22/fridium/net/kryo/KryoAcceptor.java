package io.github.asdru22.fridium.net.kryo;

import com.esotericsoftware.kryonet.Connection;
import com.esotericsoftware.kryonet.FrameworkMessage;
import com.esotericsoftware.kryonet.Listener;
import com.esotericsoftware.kryonet.Server;
import io.github.asdru22.fridium.net.Acceptor;
import io.github.asdru22.fridium.net.Link;
import io.github.asdru22.fridium.net.LinkListener;
import io.github.asdru22.fridium.net.Network;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * Lets in clients on this computer, the host's own among them, through a KryoNet server on {@link Network#PORT}. Bound
 * to loopback only: what goes through it is not encrypted, and a device id read on the way is all it takes to claim its
 * hero.
 */
public final class KryoAcceptor implements Acceptor {
    private final Server server = new Server(Network.WRITE_BUFFER, Network.OBJECT_BUFFER);
    private final Map<Integer, LinkListener> listeners = new ConcurrentHashMap<>();

    /**
     * @throws IOException if the port is taken, for instance by another host
     */
    @Override
    public void open(Function<Link, LinkListener> arrived) throws IOException {
        Network.register(server.getKryo());
        server.addListener(new Listener() {
            @Override
            public void connected(Connection connection) {
                listeners.put(connection.getID(), arrived.apply(new KryoLink(connection)));
            }

            @Override
            public void received(Connection connection, Object message) {
                var listener = listeners.get(connection.getID());
                // Keep-alives and other KryoNet internals are not game messages.
                if (listener != null && !(message instanceof FrameworkMessage)) listener.received(message);
            }

            @Override
            public void disconnected(Connection connection) {
                var listener = listeners.remove(connection.getID());
                if (listener != null) listener.closed();
            }
        });
        server.start();
        try {
            server.bind(new InetSocketAddress(InetAddress.getLoopbackAddress(), Network.PORT), null);
        } catch (IOException e) {
            server.stop();
            throw e;
        }
    }

    @Override
    public void close() {
        server.stop();
    }
}
