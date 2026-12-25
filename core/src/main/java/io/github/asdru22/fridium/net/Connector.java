package io.github.asdru22.fridium.net;

import java.io.IOException;

/**
 * One way for a client to reach a hosted game: the other side of an {@link Acceptor}.
 */
public interface Connector {
    /**
     * Connects to the game, waiting until that worked or failed; an interrupt gives up. {@code listener} hears the
     * connection from the start.
     *
     * @throws JoinFailure if there is something to tell the player about why it failed
     */
    Link connect(LinkListener listener) throws IOException;

    /**
     * Ticks to draw behind the newest snapshot, by how evenly they come this way.
     */
    float interpolationDelay();
}
