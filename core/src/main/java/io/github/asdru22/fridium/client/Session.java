package io.github.asdru22.fridium.client;

import com.badlogic.gdx.utils.Disposable;
import io.github.asdru22.fridium.net.Connector;
import io.github.asdru22.fridium.net.Invite;
import io.github.asdru22.fridium.net.kryo.KryoConnector;
import io.github.asdru22.fridium.server.GameServer;

import java.io.IOException;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * One player's stay in a game, from the room to leaving: its connection, and for the host the {@link GameServer} it
 * runs too. Screens hand it on as the player moves from the room to a level; whichever screen holds it last disposes
 * it, which closes the connection and, when hosting, the server.
 */
public final class Session implements Disposable {
    private final GameClient client;
    /**
     * Null unless this player hosts.
     */
    private final GameServer server;
    /**
     * How friends may join now; gives null where nobody may, as in a playtest or another player's game.
     */
    private final Supplier<Invite> invite;

    private Session(GameClient client, GameServer server, Supplier<Invite> invite) {
        this.client = client;
        this.server = server;
        this.invite = invite;
    }

    /**
     * Starts {@code server}, which friends may join as {@code invite} says, null for never, and joins it from this
     * computer. Disposes the server if either fails.
     */
    public static Session host(GameServer server, Supplier<Invite> invite) throws IOException {
        try {
            server.start();
            return new Session(connect(new KryoConnector()), server, invite);
        } catch (IOException e) {
            server.dispose();
            throw e;
        }
    }

    /**
     * Joins the game {@code connector} reaches, waiting until that worked or failed.
     */
    public static Session join(Connector connector) throws IOException {
        return new Session(connect(connector), null, () -> null);
    }

    private static GameClient connect(Connector connector) throws IOException {
        // Stops itself if connecting fails.
        var client = new GameClient(connector);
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

    /**
     * How friends may join now, if this player may invite any.
     */
    public Optional<Invite> invite() {
        return Optional.ofNullable(invite.get());
    }

    @Override
    public void dispose() {
        // The server first, so it stops and saves the game with the host's hero in it: were the client gone before, a tick could
        // take the host for a player who left, and end the game if everyone else is dead.
        if (server != null) server.dispose();
        client.dispose();
    }
}
