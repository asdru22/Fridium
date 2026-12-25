package io.github.asdru22.fridium.client;

import com.badlogic.gdx.utils.Disposable;
import io.github.asdru22.fridium.server.GameServer;

import java.io.IOException;
import java.net.InetAddress;

/**
 * One player's stay in a game, from the room to leaving: its connection, and for the host the {@link GameServer} it
 * runs too. Screens hand it on as the player moves from the room to a level; whichever screen holds it last disposes
 * it, which closes the connection and, when hosting, the server.
 */
public final class Session implements Disposable {
    private final GameClient client;
    private final GameServer server;

    private Session(GameClient client, GameServer server) {
        this.client = client;
        this.server = server;
    }

    /**
     * Starts {@code server} and joins it. Disposes the server if either fails.
     */
    public static Session host(GameServer server) throws IOException {
        try {
            server.start();
            return new Session(connect(InetAddress.getLoopbackAddress()), server);
        } catch (IOException e) {
            server.dispose();
            throw e;
        }
    }

    /**
     * Joins the game hosted at {@code host}.
     */
    public static Session join(InetAddress host) throws IOException {
        return new Session(connect(host), null);
    }

    private static GameClient connect(InetAddress host) throws IOException {
        // Stops itself if connecting fails.
        var client = new GameClient(host);
        client.connect();
        return client;
    }

    public GameClient client() {
        return client;
    }

    /**
     * Whether this player runs the game's server, so it hosts the game.
     */
    public boolean hosting() {
        return server != null;
    }

    @Override
    public void dispose() {
        // The server first, so it saves the game with the host's hero in it: were the client gone before, a tick could
        // take the host for a player who left, and end the game if everyone else is dead.
        if (server != null) server.dispose();
        client.dispose();
    }
}
