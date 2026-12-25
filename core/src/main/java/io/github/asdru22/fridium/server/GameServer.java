package io.github.asdru22.fridium.server;

import com.badlogic.gdx.utils.Disposable;
import com.esotericsoftware.kryonet.Connection;
import com.esotericsoftware.kryonet.Listener;
import com.esotericsoftware.kryonet.Server;
import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.Log;
import io.github.asdru22.fridium.level.MapFiles;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.net.KryoOutbox;
import io.github.asdru22.fridium.net.MessageHandlers;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.net.Outbox;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.net.Tailnet;
import io.github.asdru22.fridium.net.WireVersion;
import io.github.asdru22.fridium.server.route.RoomCatalog;
import io.github.asdru22.fridium.server.save.GameSave;
import io.github.asdru22.fridium.server.save.SaveStore;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Optional;
import java.util.Queue;
import java.util.SplittableRandom;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

/**
 * The authoritative game, hosted inside the host player's process: a KryoNet server that clients join, the
 * host's own client included, stepped {@link Network#TICK_RATE} times a second on a thread of its own. Clients first sit
 * in the {@link Room} and pick their heroes; once the host starts, the room locks and everyone enters a {@link Match}
 * on the first level. From there the party goes through doors together, so one level is in play at a time
 * ({@link Matches}). The heroes and the game's statistics, kept across matches, and the game's save are
 * the {@link Party}'s. Everything is only touched on the tick
 * thread: KryoNet's thread hands each message over through {@link #inbox}.
 */
public final class GameServer implements Disposable {
    private static final long TICK_NANOS = TimeUnit.SECONDS.toNanos(1) / Network.TICK_RATE;
    /**
     * Ticks the loop may fall behind before it stops catching up and drops them, after a stall.
     */
    private static final int MAX_BEHIND = 5;
    /**
     * Seconds between saves while nothing else saves the game. Killing the game goes back to the last save, all of it
     * together, so a mob killed again gives its loot only once; an opened chest saves at once.
     */
    private static final float AUTOSAVE = 60f;
    private final Server server = new Server(Network.WRITE_BUFFER, Network.OBJECT_BUFFER);
    private final Outbox outbox = new KryoOutbox(server);
    private final Queue<Runnable> inbox = new ConcurrentLinkedQueue<>();
    private final SplittableRandom rng = new SplittableRandom();
    private final Room room;
    /**
     * Whether other computers may join; a game for one player stays on this computer.
     */
    private final boolean open;
    private final Party party;
    /**
     * Builds the level of each room of the run, for doors.
     */
    private final RoomCatalog rooms;
    private final Level first;
    /**
     * Id of the map {@link #first} came from, null for one only in memory, such as a map being edited.
     */
    private final String firstMap;
    /**
     * What each client message about the room does, by connection id. Messages about play go to the player's match.
     */
    private final MessageHandlers<Integer> handlers = new MessageHandlers<Integer>()
        .on(Protocol.Probe.class, (id, m) -> describe(id))
        .on(Protocol.Join.class, this::join)
        .on(Protocol.PickHero.class, (id, m) -> pick(id, m.hero))
        .on(Protocol.StartMatch.class, (id, m) -> start(id))
        .on(Protocol.LeaveBehind.class, (id, m) -> leaveBehind(id, m.index, m.name));
    /**
     * The levels being played; null until the host starts.
     */
    private Matches matches;
    private boolean over;
    private float sinceSave;
    private Thread thread;
    private volatile boolean running;
    /**
     * Whether a tick broke off halfway: the game is then in no state to be saved, and its last save stands.
     */
    private volatile boolean failed;

    private GameServer(Level first, String firstMap, int capacity, RoomCatalog rooms, Function<Room, Party> party) {
        this.first = first;
        this.firstMap = firstMap;
        this.rooms = rooms;
        this.room = new Room(capacity);
        this.open = capacity > 1;
        this.party = party.apply(room);
    }

    /**
     * A new game for at most {@code capacity} players, who all enter {@code first}, loaded from the map with id
     * {@code firstMap} (null for one only in memory), when it starts, each hero beginning as {@code preset} says, or
     * {@link HeroStart#basic} when it is null. Rooms of the run are built by {@code rooms}. Saved in {@code saves},
     * or never when it is null.
     */
    public static GameServer fresh(Level first, String firstMap, int capacity, HeroPreset preset,
                                   RoomCatalog rooms, SaveStore saves) {
        return new GameServer(first, firstMap, capacity, rooms,
            room -> Party.fresh(room, preset, saves, newSaveId(), new SplittableRandom().nextLong(),
                System::currentTimeMillis));
    }

    /**
     * The game {@code save} kept, going on in {@code lobby}, kept in {@code saves}: its players join from the same
     * computers to get their heroes back, and the lobby's doors wait for them.
     *
     * @throws IllegalArgumentException if the save is from an older version, or names a skill, item, enchantment or
     *                                  effect that does not exist
     */
    public static GameServer restore(Level lobby, int capacity, RoomCatalog rooms, SaveStore saves, GameSave save) {
        return new GameServer(lobby, MapFiles.LOBBY, capacity, rooms,
            room -> Party.restore(room, saves, save, System::currentTimeMillis));
    }

    private static String newSaveId() {
        return new SimpleDateFormat("yyyyMMdd-HHmmss").format(new Date());
    }

    /**
     * Opens the port and starts ticking. Throws if the port is taken, for instance by another host. Computers that are
     * neither this one nor on its Tailscale network are cut off at once: the port is open to the whole local network,
     * where anyone could read a device id, all it takes to claim its hero.
     */
    public void start() throws IOException {
        Network.register(server.getKryo());
        server.addListener(new Listener() {
            @Override
            public void connected(Connection connection) {
                var from = connection.getRemoteAddressTCP();
                if (from == null || !Tailnet.mayJoin(from.getAddress())) connection.close();
            }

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
            server.bind(open ? new InetSocketAddress(Network.PORT)
                : new InetSocketAddress(InetAddress.getLoopbackAddress(), Network.PORT), null);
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
                if (matches != null) step();
                next += TICK_NANOS;
                long wait = next - System.nanoTime();
                if (wait > 0) TimeUnit.NANOSECONDS.sleep(wait);
                else if (-wait > MAX_BEHIND * TICK_NANOS) next = System.nanoTime();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (RuntimeException | Error e) {
            // Closing the port disconnects every client, which sends them back to the menu instead of freezing.
            Log.error("Server", "Tick failed, stopping", e);
            failed = true;
            running = false;
            server.stop();
        }
    }

    /**
     * One tick of every match, then what it asked for between ticks: the end of the game, or a save that is due, as
     * after a move through a door, a hero's death or an opened chest.
     */
    private void step() {
        if (over) return;
        boolean due = matches.tick(Network.TICK);
        if (matches.over()) {
            over = true;
            room.end();
            try {
                party.over();
            } catch (UncheckedIOException e) {
                // The players still read their summary: only the save stays behind.
                Log.error("Server", "Deleting the finished game's save failed", e);
            }
            return;
        }
        sinceSave += Network.TICK;
        if (due || sinceSave >= AUTOSAVE) save();
    }

    /**
     * Room messages first; the rest belong to the match, once there is one. KryoNet's keep-alives fit neither.
     */
    private void handle(int connection, Object message) {
        if (!handlers.handle(connection, message) && matches != null) matches.handle(connection, message);
    }

    /**
     * Tells a client looking for games about this one.
     */
    private void describe(int connection) {
        room.info().ifPresent(info -> outbox.toOne(connection, info));
    }

    /**
     * Seats the player; one coming back to a started game from the computer its hero is kept for enters the lobby.
     */
    private void join(int connection, Protocol.Join join) {
        var refusal = join.version == WireVersion.CURRENT ? room.join(connection, join.device, join.name)
            : Optional.of("The host plays another version");
        if (refusal.isPresent()) {
            var refused = new Protocol.Refused();
            refused.reason = refusal.get();
            outbox.toOne(connection, refused);
            Log.info("Server", "Client " + connection + " refused: " + refused.reason);
            return;
        }
        Log.info("Server", "Client " + connection + " joined as " + room.name(connection));
        sendRoom();
        if (matches == null) return;
        party.bind(connection);
        matches.enter(connection);
        save();
    }

    private void pick(int connection, HeroClass hero) {
        if (room.pick(connection, hero)) sendRoom();
    }

    /**
     * Starts the game if the host asked and everyone has a hero: every seated player enters the first level.
     */
    private void start(int connection) {
        if (!party.canStart() || !room.start(connection)) return;
        sendRoom();
        for (int id : room.connections()) party.bind(id);
        matches = new Matches(outbox, party, first, firstMap, rooms, rng);
        matches.start();
        save();
        Log.info("Server", "Game started with " + party.players().size + " players");
    }

    /**
     * Makes the lobby's doors wait for every away player whose hero lives.
     */
    private void awaitAway() {
        if (matches != null) matches.awaitAway();
    }

    /**
     * Takes an away player's hero out of the game, if the host asked.
     */
    private void leaveBehind(int connection, int index, String name) {
        if (!room.hosts(connection) || name == null || !party.leaveBehind(index, name)) return;
        Log.info("Server", name + " was left behind");
        awaitAway();
        sendRoom();
        save();
    }

    /**
     * Tells every seated client who sits where with which hero, as each sees it.
     */
    private void sendRoom() {
        for (int id : room.connections()) outbox.toOne(id, room.state(id));
    }

    private void leave(int connection) {
        if (!room.leave(connection)) return;
        if (party.leave(connection).isPresent() && matches != null) matches.leave(connection);
        sendRoom();
        if (matches != null) {
            awaitAway();
            save();
        }
        Log.info("Server", "Client " + connection + " left");
    }

    private void save() {
        sinceSave = 0;
        if (matches == null || over || failed) return;
        try {
            matches.capture();
            party.save();
        } catch (RuntimeException e) {
            Log.error("Server", "Saving failed", e);
        }
    }

    /**
     * Stops ticking and closes the port, disconnecting every client. A started game is saved first, unless a tick
     * failed.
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
        // The tick thread has stopped, so the game is this thread's now.
        save();
        server.stop();
    }
}
