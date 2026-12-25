package io.github.asdru22.fridium.net;

import java.io.IOException;
import java.util.function.Function;

/**
 * One way for clients to reach a hosted game, such as {@link io.github.asdru22.fridium.net.kryo.KryoAcceptor} for those
 * on this computer. A server may have several open at once.
 */
public interface Acceptor {
    /**
     * Starts letting clients in. Each one's connection goes to {@code arrived}, which answers with who hears it; called
     * on threads of the network.
     *
     * @throws IOException if nobody could ever join this way
     */
    void open(Function<Link, LinkListener> arrived) throws IOException;

    /**
     * Lets nobody else in and hangs up on everyone who came this way. May be called again, or without {@link #open}.
     */
    void close();
}
