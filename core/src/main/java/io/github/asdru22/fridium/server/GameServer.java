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
import io.github.asdru22.fridium.server.save.GameSave;
import io.github.asdru22.fridium.server.save.SaveStore;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Queue;
import java.util.SplittableRandom;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

/**
 * The authoritative game, hosted inside the host player's process: a KryoNet server on localhost that clients join, the
 * host's own client included, stepped {@link Network#TICK_RATE} times a second on a thread of its own. Clients first sit
 * in the {@link Room} and pick their heroes; once the host starts, the room locks and everyone enters a {@link Match}
 * on the first level. A door moves the whole party to a new match on another level. The heroes and the game's
 * statistics, kept across matches, and the game's save are the {@link Party}'s. Everything is only touched on the tick
 * thread: KryoNet's thread hands each message over through {@link #inbox}.
 */
public final class GameServer implements Disposable {
    private static final long TICK_NANOS = TimeUnit.SECONDS.toNanos(1) / Network.TICK_RATE;
    /**
     * Ticks the loop may fall behind before it stops catching up and drops them, after a stall.
     */
    private static final int MAX_BEHIND = 5;
    /**
     * Seconds between saves while nothing else saves the game.
     */
    private static final float AUTOSAVE = 60f;
    private final Server server = new Server(Network.WRITE_BUFFER, Network.OBJECT_BUFFER);
    private final Outbox outbox = new KryoOutbox(server);
    private final Queue<Runnable> inbox = new ConcurrentLinkedQueue<>();
    private final SplittableRandom rng = new SplittableRandom();
    private final Room room;
    private final Party party;
    /**
     * Loads a map by id, for doors.
     */
    private final Function<String, Level> maps;
    private final Level first;
    /**
     * Id of the map {@link #first} came from, null for one only in memory, such as a map being edited.
     */
    private final String firstMap;
    /**
     * What each client message about the room does, by connection id. Messages about play go to the {@link #match}.
     */
    private final MessageHandlers<Integer> handlers = new MessageHandlers<Integer>()
        .on(Protocol.Join.class, (id, m) -> join(id, m.name))
        .on(Protocol.PickHero.class, (id, m) -> pick(id, m.hero))
        .on(Protocol.StartMatch.class, (id, m) -> start(id))
        .on(Protocol.LeaveBehind.class, (id, m) -> leaveBehind(id, m.name));
    /**
     * The level being played; null until the host starts.
     */
    private Match match;
    /**
     * Whether {@link #match} is in the lobby, where heroes respawn, nothing is recorded and doors wait for away players.
     */
    private boolean inLobby;
    private boolean over;
    private float sinceSave;
    private Thread thread;
    private volatile boolean running;

    private GameServer(Level first, String firstMap, int capacity, Function<String, Level> maps,
                       Function<Room, Party> party) {
        this.first = first;
        this.firstMap = firstMap;
        this.maps = maps;
        this.room = new Room(capacity);
        this.party = party.apply(room);
    }

    /**
     * A new game for at most {@code capacity} players, who all enter {@code first}, loaded from the map with id
     * {@code firstMap} (null for one only in memory), when it starts, each hero beginning as {@code preset} says, or
     * {@link HeroStart#basic} when it is null. Doors load their maps through {@code maps}. Saved in {@code saves},
     * or never when it is null.
     */
    public static GameServer fresh(Level first, String firstMap, int capacity, HeroPreset preset,
                                   Function<String, Level> maps, SaveStore saves) {
        return new GameServer(first, firstMap, capacity, maps,
            room -> Party.fresh(room, preset, saves, newSaveId(), System::currentTimeMillis));
    }

    /**
     * The game {@code save} kept, going on in {@code lobby}, kept in {@code saves}: its players join under their
     * saved names to get their heroes back, and the lobby's doors wait for them.
     *
     * @throws IllegalArgumentException if the save names a skill, item or enchantment that does not exist
     */
    public static GameServer restore(Level lobby, int capacity, Function<String, Level> maps, SaveStore saves,
                                     GameSave save) {
        return new GameServer(lobby, MapFiles.LOBBY, capacity, maps,
            room -> Party.restore(room, saves, save, System::currentTimeMillis));
    }

    private static String newSaveId() {
        return new SimpleDateFormat("yyyyMMdd-HHmmss").format(new Date());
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
                if (match != null) step();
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
     * One tick of the match, then what it asked for between ticks: the end of the game, a move through a door, or a
     * save that is due.
     */
    private void step() {
        match.tick(Network.TICK);
        if (over) return;
        if (match.over()) {
            over = true;
            party.over();
            return;
        }
        var crossing = match.crossing();
        if (crossing != null) move(party.destination(crossing, inLobby));
        sinceSave += Network.TICK;
        if (sinceSave >= AUTOSAVE) save();
    }

    /**
     * Room messages first; the rest belong to the match, once there is one. KryoNet's keep-alives fit neither.
     */
    private void handle(int connection, Object message) {
        if (!handlers.handle(connection, message) && match != null) match.handle(connection, message);
    }

    /**
     * Seats the player; one coming back to a started game under the name of its hero enters the current level.
     */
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
        if (match == null) return;
        party.bind(connection);
        match.enter(connection);
        awaitAway();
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
        enterLevel(firstMap, first, null);
        save();
        Log.info("Server", "Game started with " + party.players().size + " players");
    }

    /**
     * Moves every player to the map with id {@code map}: a new match there, which each enters. A map that cannot be
     * loaded leaves the party where it is.
     */
    private void move(String map) {
        Level level;
        try {
            level = maps.apply(map);
        } catch (RuntimeException e) {
            Log.error("Server", "Door to " + map + " leads nowhere", e);
            match.stayAfterCrossing();
            return;
        }
        party.reached(map);
        enterLevel(map, level, match.map());
        save();
        Log.info("Server", "Party moved to " + map);
    }

    /**
     * Starts the match on {@code level} and brings every player in: through the doors leading back to the map with id
     * {@code from}, or at the hero spawns when it is null.
     */
    private void enterLevel(String map, Level level, String from) {
        inLobby = MapFiles.LOBBY.equals(map);
        match = new Match(map, level, outbox, party.players(), rng, party.record(), inLobby);
        match.arriveFrom(from);
        for (var entry : party.players()) match.enter(entry.key);
        awaitAway();
    }

    /**
     * Makes the lobby's doors wait for every away player whose hero lives; doors elsewhere never wait.
     */
    private void awaitAway() {
        if (match != null) match.await(inLobby ? party.awaited() : List.of());
    }

    /**
     * Takes an away player's hero out of the game, if the host asked.
     */
    private void leaveBehind(int connection, String name) {
        if (!room.hosts(connection) || name == null || !party.leaveBehind(name)) return;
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
        var player = party.leave(connection);
        if (player != null && match != null) match.leave(player);
        sendRoom();
        if (match != null) {
            awaitAway();
            save();
        }
        Log.info("Server", "Client " + connection + " left");
    }

    private void save() {
        sinceSave = 0;
        if (match == null || over) return;
        try {
            party.save();
        } catch (RuntimeException e) {
            Log.error("Server", "Saving failed", e);
        }
    }

    /**
     * Stops ticking and closes the port, disconnecting every client. A started game is saved first.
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
