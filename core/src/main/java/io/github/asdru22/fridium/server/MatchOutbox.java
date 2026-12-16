package io.github.asdru22.fridium.server;

import com.badlogic.gdx.utils.IntMap;
import io.github.asdru22.fridium.net.Outbox;

/**
 * The server's {@link Outbox} as one {@link Match} sees it: "every client" means every player in that match, so a
 * level's snapshots and events never reach players on another level.
 */
final class MatchOutbox implements Outbox {
    private final Outbox server;
    /**
     * The match's players by connection id, which the match adds and removes.
     */
    private final IntMap<Player> players;

    MatchOutbox(Outbox server, IntMap<Player> players) {
        this.server = server;
        this.players = players;
    }

    @Override
    public void toOne(int connection, Object message) {
        server.toOne(connection, message);
    }

    @Override
    public void toAll(Object message) {
        for (int connection : connections()) server.toOne(connection, message);
    }

    @Override
    public int[] connections() {
        // A fresh iterator: the match may be iterating its players while it sends.
        return new IntMap.Keys(players).toArray().toArray();
    }
}
