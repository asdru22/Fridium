package io.github.asdru22.fridium.server;

import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.IntMap;
import com.esotericsoftware.kryonet.Connection;
import com.esotericsoftware.kryonet.Listener;
import com.esotericsoftware.kryonet.Server;
import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.Log;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.net.KryoOutbox;
import io.github.asdru22.fridium.net.MessageHandlers;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.net.Outbox;
import io.github.asdru22.fridium.net.Protocol;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.Queue;
import java.util.SplittableRandom;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.TimeUnit;

/**
 * The authoritative game, hosted inside the host player's process: a KryoNet server on localhost that clients join, the
 * host's own client included, stepped {@link Network#TICK_RATE} times a second on a thread of its own. Clients first sit
 * in the {@link Room} and pick their heroes; once the host starts, the room locks and everyone enters a {@link Match}
 * on the first level. The game's statistics are kept in one {@link GameRecord} across its matches. Everything is only touched on the tick thread: KryoNet's thread hands each message over through
 * {@link #inbox}.
 */
public final class GameServer implements Disposable {
    private static final long TICK_NANOS = TimeUnit.SECONDS.toNanos(1) / Network.TICK_RATE;
    /**
     * Ticks the loop may fall behind before it stops catching up and drops them, after a stall.
     */
    private static final int MAX_BEHIND = 5;
    private final Server server = new Server(Network.WRITE_BUFFER, Network.OBJECT_BUFFER);
    private final Outbox outbox = new KryoOutbox(server);
    private final Queue<Runnable> inbox = new ConcurrentLinkedQueue<>();
    private final SplittableRandom rng = new SplittableRandom();
    private final Room room;
    private final Level first;
    /**
     * Whether {@link #first} is the lobby, where heroes respawn and nothing is recorded.
     */
    private final boolean firstIsLobby;
    private final GameRecord record = new GameRecord();
    /**
     * The preset every hero starts from, or null for {@link HeroStart#basic}.
     */
    private final HeroPreset preset;
    /**
     * Each player of the started game, by connection id; empty before. Tick thread only.
     */
    private final IntMap<Player> players = new IntMap<>();
    /**
     * What each client message about the room does, by connection id. Messages about play go to the {@link #match}.
     */
    private final MessageHandlers<Integer> handlers = new MessageHandlers<Integer>()
        .on(Protocol.Join.class, (id, m) -> join(id, m.name))
        .on(Protocol.PickHero.class, (id, m) -> pick(id, m.hero))
        .on(Protocol.StartMatch.class, (id, m) -> start(id));
    /**
     * The level being played; null until the host starts.
     */
    private Match match;
    private Thread thread;
    private volatile boolean running;

    /**
     * A game for at most {@code capacity} players, who all enter {@code first}, the lobby if {@code lobby}, when it
     * starts, each hero beginning as {@code preset} says, or {@link HeroStart#basic} when it is null.
     */
    public GameServer(Level first, boolean lobby, int capacity, HeroPreset preset) {
        this.first = first;
        this.firstIsLobby = lobby;
        this.preset = preset;
        this.room = new Room(capacity);
    }

    /**
     * Opens the port on localhost and starts ticking. Throws if the port is taken, for instance by another host.
     */
    public void start() throws IOException {
        Network.register(server.getKryo());
        server.addListener(new Listener() {
            @Override
            public void disconnected(Connection connection) {
                int id = connection.getID();
                inbox.add(() -> leave(id));
            }

            @Override
            public void received(Connection connection, Object message) {
                int id = connection.getID();
                inbox.add(() -> handle(id, message));
            }
        });
        server.start();
        try {
            server.bind(new InetSocketAddress(Network.HOST, Network.PORT), null);
        } catch (IOException e) {
            server.stop();
            throw e;
        }
        running = true;
        thread = new Thread(this::loop, "Fridium server");
        thread.setDaemon(true);
        thread.start();
    }

    private void loop() {
        long next = System.nanoTime();
        try {
            while (running) {
                for (Runnable r; (r = inbox.poll()) != null; ) r.run();
                if (match != null) match.tick(Network.TICK);
                next += TICK_NANOS;
                long wait = next - System.nanoTime();
                if (wait > 0) TimeUnit.NANOSECONDS.sleep(wait);
                else if (-wait > MAX_BEHIND * TICK_NANOS) next = System.nanoTime();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (RuntimeException e) {
            // Closing the port disconnects every client, which sends them back to the menu instead of freezing.
            Log.error("Server", "Tick failed, stopping", e);
            running = false;
            server.stop();
        }
    }

    /**
     * Room messages first; the rest belong to the match, once there is one. KryoNet's keep-alives fit neither.
     */
    private void handle(int connection, Object message) {
        if (!handlers.handle(connection, message) && match != null) match.handle(connection, message);
    }

    private void join(int connection, String name) {
        var refusal = room.join(connection, name);
        if (refusal.isPresent()) {
            var refused = new Protocol.Refused();
            refused.reason = refusal.get();
            outbox.toOne(connection, refused);
            Log.info("Server", "Client " + connection + " refused: " + refused.reason);
            return;
        }
        Log.info("Server", "Client " + connection + " joined as " + room.name(connection));
        sendRoom();
    }

    private void pick(int connection, HeroClass hero) {
        if (room.pick(connection, hero)) sendRoom();
    }

    /**
     * Starts the game if the host asked and everyone has a hero: every seated player enters the first level.
     */
    private void start(int connection) {
        if (!room.start(connection)) return;
        sendRoom();
        for (int id : room.connections()) {
            var hero = room.hero(id);
            var sheet = HeroSheet.of(preset == null ? HeroStart.basic(hero) : preset.startFor(hero));
            players.put(id, new Player(room.name(id), sheet));
            record.join(id, room.name(id), hero, sheet.progress().level());
        }
        match = new Match(first, outbox, players, rng, record, firstIsLobby);
        for (int id : room.connections()) match.enter(id);
        Log.info("Server", "Game started with " + players.size + " players");
    }

    /**
     * Tells every seated client who sits where with which hero, as each sees it.
     */
    private void sendRoom() {
        for (int id : room.connections()) outbox.toOne(id, room.state(id));
    }

    private void leave(int connection) {
        if (!room.leave(connection)) return;
        var player = players.remove(connection);
        if (player != null && match != null) match.leave(player);
        if (!room.started()) sendRoom();
        Log.info("Server", "Client " + connection + " left");
    }

    /**
     * Stops ticking and closes the port, disconnecting every client.
     */
    @Override
    public void dispose() {
        running = false;
        if (thread != null) {
            try {
                thread.join(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        server.stop();
    }
}
