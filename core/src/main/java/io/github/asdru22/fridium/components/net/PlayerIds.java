package io.github.asdru22.fridium.components.net;

/**
 * Server side: which player plays on each connection, by its id in the game. A player who comes back has a new
 * connection but the same id, so what is its own (such as loot rolled for it) is kept by id and looked up through this
 * whenever it is sent or taken.
 */
@FunctionalInterface
public interface PlayerIds {
    /**
     * The id of the player on {@code connection}, or null if nobody plays on it.
     */
    String of(int connection);

    /**
     * Each connection its own player, whose id is the connection's number: for worlds where nobody comes back on a new
     * connection, such as in tests.
     */
    static PlayerIds byConnection() {
        return Integer::toString;
    }
}
