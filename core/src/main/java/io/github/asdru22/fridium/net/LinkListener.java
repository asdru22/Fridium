package io.github.asdru22.fridium.net;

/**
 * Hears what happens on a {@link Link}, on threads of the network: it only hands things over, and never touches a
 * world.
 */
public interface LinkListener {
    void received(Object message);

    /**
     * The connection was closed by either end, or lost.
     */
    void closed();
}
