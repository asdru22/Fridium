package io.github.asdru22.fridium.net;

/**
 * Where the server sends its messages: one client, or every connected one. {@link Connections} sends them over the
 * network; tests record them instead, so server rules can be checked without opening a port.
 */
public interface Outbox {
    /**
     * Sends {@code message} to the client of {@code connection}.
     */
    void toOne(int connection, Object message);

    /**
     * Sends {@code message} to every connected client.
     */
    void toAll(Object message);

    /**
     * The id of every connected client.
     */
    int[] connections();
}
