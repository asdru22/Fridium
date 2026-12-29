package io.github.asdru22.fridium.net.kryo;

import com.esotericsoftware.kryonet.Client;
import com.esotericsoftware.kryonet.Connection;
import com.esotericsoftware.kryonet.FrameworkMessage;
import com.esotericsoftware.kryonet.Listener;
import io.github.asdru22.fridium.net.Connector;
import io.github.asdru22.fridium.net.JoinFailure;
import io.github.asdru22.fridium.net.Link;
import io.github.asdru22.fridium.net.LinkListener;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.strings.Txt;

import java.io.IOException;
import java.net.InetAddress;

/**
 * Joins the game hosted on this computer, through its {@link KryoAcceptor}: how the host's own client plays, and a
 * second copy of the game open for testing.
 */
public final class KryoConnector implements Connector {
    /**
     * Milliseconds to wait for the host to answer.
     */
    private static final int TIMEOUT = 3000;

    @Override
    public Link connect(LinkListener listener) throws IOException {
        var client = new Client(Network.WRITE_BUFFER, Network.OBJECT_BUFFER);
        Network.register(client.getKryo());
        client.addListener(new Listener() {
            @Override
            public void received(Connection connection, Object message) {
                // Keep-alives and other KryoNet internals are not game messages.
                if (!(message instanceof FrameworkMessage)) listener.received(message);
            }

            @Override
            public void disconnected(Connection connection) {
                listener.closed();
            }
        });
        client.start();
        try {
            client.connect(TIMEOUT, InetAddress.getLoopbackAddress(), Network.PORT);
        } catch (IOException e) {
            client.stop();
            throw new JoinFailure(Txt.JOIN_NO_LOCAL_GAME, e);
        }
        return new Link() {
            @Override
            public void send(Object message) {
                client.sendTCP(message);
            }

            @Override
            public void close() {
                client.stop();
            }
        };
    }

    @Override
    public float interpolationDelay() {
        return Network.LOCAL_DELAY;
    }
}
