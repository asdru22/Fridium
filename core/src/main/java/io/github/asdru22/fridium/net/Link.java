package io.github.asdru22.fridium.net;

/**
 * One end of an open connection between a client and the server, whatever carries it. Any thread may use it. What comes
 * from the other end goes to the {@link LinkListener} it was opened with.
 */
public interface Link {
    /**
     * Sends {@code message}, a {@link Protocol} one, without waiting for it to go out. Goes nowhere once the connection
     * is closed.
     */
    void send(Object message);

    /**
     * Hangs up.
     */
    void close();
}
