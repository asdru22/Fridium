package io.github.asdru22.fridium.server;

import com.badlogic.gdx.utils.Disposable;
import io.github.asdru22.fridium.Log;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.level.MapFiles;
import io.github.asdru22.fridium.net.Acceptor;
import io.github.asdru22.fridium.net.Connections;
import io.github.asdru22.fridium.net.DeviceIds;
import io.github.asdru22.fridium.net.Link;
import io.github.asdru22.fridium.net.LinkListener;
import io.github.asdru22.fridium.net.MessageHandlers;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.net.WireVersion;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.server.route.RoomCatalog;
import io.github.asdru22.fridium.server.save.GameSave;
import io.github.asdru22.fridium.server.save.SaveStore;
import io.github.asdru22.fridium.server.start.HeroPreset;
import io.github.asdru22.fridium.server.start.HeroStart;
import io.github.asdru22.fridium.strings.Txt;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Queue;
import java.util.SplittableRandom;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

/**
 * The authoritative game, hosted inside the host player's process: clients join it through its {@link Acceptor}s, the
 * host's own client included. It is stepped {@link Network#TICK_RATE} times a second on a thread of its own. Clients first sit
 * in the {@link Room} and pick their heroes; once the host starts, the room locks and everyone enters a {@link Match}
 * on the first level. From there the party goes through doors together, so one level is in play at a time
 * ({@link Matches}). The heroes and the game's statistics, kept across matches, and the game's save are
 * the {@link Party}'s. When the game is over and everyone still there asks to play again, the same room opens for a new
 * game with a new {@link Party}. Everything is only touched on the tick
 * thread: the network's threads hand each message over through {@link #inbox}.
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
    /**
     * How clients reach the game.
     */
    private final List<Acceptor> acceptors;
    private final Connections clients = new Connections();
    private final Queue<Runnable> inbox = new ConcurrentLinkedQueue<>();
    private final SplittableRandom rng = new SplittableRandom();
    private final Room room;
    /**
     * Makes the party of the next game, played in the same room after this one.
     */
    private final Function<Room, Party> nextParty;
    private Party party;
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
        .on(Protocol.LeaveBehind.class, (id, m) -> leaveBehind(id, m.index, m.name))
        .on(Protocol.PlayAgain.class, (id, m) -> again(id));
    /**
     * The levels being played; null while the players are in the room.
     */
    private Matches matches;
    private boolean over;
    private float sinceSave;
    /**
     * Whether the latest save failed, so the host is told only once until one works again.
     */
    private boolean unsaved;
    private Thread thread;
    private volatile boolean running;
    /**
     * Whether a tick broke off halfway: the game is then in no state to be saved, and its last save stands.
     */
    private volatile boolean failed;

    private GameServer(List<Acceptor> acceptors, Level first, String firstMap, int capacity, RoomCatalog rooms,
                       Function<Room, Party> party, Function<Room, Party> nextParty) {
        this.first = first;
        this.firstMap = firstMap;
        this.rooms = rooms;
        this.room = new Room(capacity);
        this.acceptors = acceptors;
        this.party = party.apply(room);
        this.nextParty = nextParty;
    }

    /**
     * A new game reached through {@code acceptors}, for at most {@code capacity} players, who all enter {@code first},
     * loaded from the map with id {@code firstMap} (null for one only in memory), when it starts, each hero beginning
     * as {@code preset} says, or {@link HeroStart#basic} when it is null. Rooms of the run are built by {@code rooms}.
     * Saved in {@code saves}, or never when it is null.
     */
    public static GameServer fresh(List<Acceptor> acceptors, Level first, String firstMap, int capacity,
                                   HeroPreset preset, RoomCatalog rooms, SaveStore saves) {
        var party = freshParty(preset, saves);
        return new GameServer(acceptors, first, firstMap, capacity, rooms, party, party);
    }

    /**
     * Makes a new game's party, with a save id and a seed of its own each time.
     */
    private static Function<Room, Party> freshParty(HeroPreset preset, SaveStore saves) {
        return room -> Party.fresh(room, preset, saves, newSaveId(), new SplittableRandom().nextLong(),
            System::currentTimeMillis);
    }

    /**
     * The game {@code save} kept, reached through {@code acceptors}, going on in {@code lobby}, kept in {@code saves}:
     * its players join from the same computers to get their heroes back, and the lobby's doors wait for them. Playing
     * again after it is a new game, kept there too.
     *
     * @throws IllegalArgumentException if the save is from another version, or names a skill, item, enchantment or
     *                                  effect that does not exist
     */
    public static GameServer restore(List<Acceptor> acceptors, Level lobby, int capacity, RoomCatalog rooms,
                                     SaveStore saves, GameSave save) {
        return new GameServer(acceptors, lobby, MapFiles.LOBBY, capacity, rooms,
            room -> Party.restore(room, saves, save, System::currentTimeMillis), freshParty(null, saves));
    }

    private static String newSaveId() {
        // Without the computer's language, some of which have digits of their own that no file name may have.
        return DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss", Locale.ROOT).format(LocalDateTime.now());
    }

    /**
     * Opens the game to clients and starts ticking. Throws if one of its {@link Acceptor}s cannot open, for instance as
     * another host has the port; {@link #dispose} then closes the others.
     */
    public void start() throws IOException {
        for (var acceptor : acceptors) acceptor.open(this::arrived);
        running = true;
        thread = new Thread(this::loop, "Fridium server");
        thread.setDaemon(true);
        thread.start();
    }

    /**
     * Gives a new client its id; what it sends, and its leaving, wait for the tick thread.
     */
    private LinkListener arrived(Link link) {
        int id = clients.add(link);
        return new LinkListener() {
            @Override
            public void received(Object message) {
                inbox.add(() -> handle(id, message));
            }

            @Override
            public void closed() {
                inbox.add(() -> leave(id));
            }
        };
    }

    private void loop() {
        long next = System.nanoTime();
        try {
            while (running) {
                // Stopped while there is more: what it says of players hung up on must not get into the last save.
                for (Runnable r; (r = inbox.poll()) != null && running; ) r.run();
                if (matches != null) step();
                next += TICK_NANOS;
                long wait = next - System.nanoTime();
                if (wait > 0) TimeUnit.NANOSECONDS.sleep(wait);
                else if (-wait > MAX_BEHIND * TICK_NANOS) next = System.nanoTime();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (RuntimeException | Error e) {
            // Hanging up on every client sends them back to the menu instead of freezing.
            Log.error("Server", "Tick failed, stopping", e);
            failed = true;
            running = false;
            hangUp();
        }
        // Here and not where it is stopped, so no other thread ever touches the game or its save.
        save();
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
            // How many are there to ask for another game.
            sendRoom();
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
     * Room messages first; the rest belong to the match, once there is one.
     */
    private void handle(int connection, Object message) {
        // Gone meanwhile: seating it now would leave a player nobody plays.
        if (!clients.contains(connection)) return;
        if (!handlers.handle(connection, message) && matches != null) matches.handle(connection, message);
    }

    /**
     * Tells a client looking for games about this one.
     */
    private void describe(int connection) {
        room.info().ifPresent(info -> clients.toOne(connection, info));
    }

    /**
     * Seats the player; one coming back to a started game from the computer its hero is kept for enters the lobby.
     */
    private void join(int connection, Protocol.Join join) {
        // Sits already: binding it again would give it a second body.
        if (room.name(connection) != null) return;
        var refusal = join.version == WireVersion.CURRENT ? room.join(connection, DeviceIds.checked(join.device), join.name)
            : Optional.of(Txt.REFUSED_VERSION);
        if (refusal.isPresent()) {
            var refused = new Protocol.Refused();
            refused.reason = refusal.get().key();
            clients.toOne(connection, refused);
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
        matches = new Matches(clients, party, first, firstMap, rooms, rng);
        matches.start();
        save();
        Log.info("Server", "Game started with " + party.players().size + " players");
    }

    /**
     * The player wants to play again after the end of the game: a new one, once everyone still there does.
     */
    private void again(int connection) {
        if (!room.again(connection)) return;
        reopen();
        sendRoom();
    }

    /**
     * Brings everyone back into the room for a new game, if the last one is over and all who are left want it.
     */
    private void reopen() {
        if (!room.reopen()) return;
        matches = null;
        over = false;
        party = nextParty.apply(room);
        Log.info("Server", "Everyone plays again");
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
        for (int id : room.connections()) {
            var state = room.state(id);
            state.ready &= party.canStart();
            clients.toOne(id, state);
        }
    }

    private void leave(int connection) {
        clients.remove(connection);
        if (!room.leave(connection)) return;
        if (party.leave(connection).isPresent() && matches != null) matches.leave(connection);
        // It may have been the only one who did not ask to play again.
        reopen();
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
            unsaved = false;
        } catch (RuntimeException e) {
            Log.error("Server", "Saving failed", e);
            if (!unsaved) warnHost();
            unsaved = true;
        }
    }

    /**
     * Tells the host that the game could not be saved: what is played from now on may be lost.
     */
    private void warnHost() {
        for (int id : room.connections()) if (room.hosts(id)) {
            var denied = new Protocol.Denied();
            denied.reason = Txt.SAVE_FAILED;
            clients.toOne(id, denied);
        }
    }

    /**
     * Hangs up on every client and stops ticking, without waiting for it: the tick thread saves a started game as it
     * ends, unless a tick failed. The program does not end before that is done.
     */
    @Override
    public void dispose() {
        running = false;
        // The tick thread is a daemon, so that a crashed game does not live on in it; this one is not.
        if (thread != null) new Thread(this::awaitEnd, "Fridium server end").start();
        hangUp();
    }

    private void awaitEnd() {
        try {
            thread.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void hangUp() {
        acceptors.forEach(Acceptor::close);
    }
}
