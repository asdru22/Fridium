package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.net.PlayerNames;
import io.github.asdru22.fridium.net.Protocol;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Who plays, before the game starts: each client takes a seat under a name, then picks a hero no one else has, or
 * drops it again. The host, the first to sit, starts the game once everyone has a hero; from then on the room is
 * locked and turns every newcomer away. Pure rules, no network: the {@link GameServer} sends what changed.
 * Seats are keyed by connection id and kept in join order.
 */
public final class Room {
    /**
     * Most players a game can hold, however many heroes there are.
     */
    public static final int MAX_PLAYERS = 4;

    private final int capacity;
    private final Map<Integer, Seat> seats = new LinkedHashMap<>();
    private boolean locked;

    /**
     * A room for at most {@code capacity} players.
     */
    public Room(int capacity) {
        if (capacity < 1) throw new IllegalArgumentException("Room for " + capacity + " players");
        this.capacity = capacity;
    }

    /**
     * Players a hosted game takes: one per hero, since no two may play the same one, and at most {@link #MAX_PLAYERS}.
     */
    public static int capacity() {
        return Math.min(MAX_PLAYERS, HeroClass.values().length);
    }

    /**
     * Seats {@code connection} as {@code name}, {@linkplain PlayerNames#clean cleaned}. Empty if it sat down, or sat
     * already; otherwise why it may not, to tell the player.
     */
    public Optional<String> join(int connection, String name) {
        if (seats.containsKey(connection)) return Optional.empty();
        if (locked) return Optional.of("Game already started");
        if (seats.size() >= capacity) return Optional.of("Room is full");
        var clean = PlayerNames.clean(name);
        if (clean.isEmpty()) return Optional.of("Name it with letters or digits");
        for (var seat : seats.values())
            if (seat.name.equalsIgnoreCase(clean)) return Optional.of("Name " + clean + " is taken");
        seats.put(connection, new Seat(clean));
        return Optional.empty();
    }

    /**
     * Gives {@code connection} {@code hero}, or drops its hero when {@code hero} is null. False, changing nothing, if
     * it has no seat, the game started, or another player has that hero.
     */
    public boolean pick(int connection, HeroClass hero) {
        var seat = seats.get(connection);
        if (seat == null || locked || seat.hero == hero) return false;
        if (hero != null) for (var other : seats.values()) if (other.hero == hero) return false;
        seat.hero = hero;
        return true;
    }

    /**
     * Frees the seat of {@code connection} and its hero; the next player in join order hosts if it was the host.
     * False if it had none.
     */
    public boolean leave(int connection) {
        return seats.remove(connection) != null;
    }

    /**
     * Whether the game may start: someone is seated and every seated player has a hero.
     */
    public boolean ready() {
        return !seats.isEmpty() && seats.values().stream().allMatch(seat -> seat.hero != null);
    }

    /**
     * Locks the room if {@code connection} hosts it and it is {@link #ready}. False, changing nothing, otherwise or
     * once it started.
     */
    public boolean start(int connection) {
        if (locked || !ready() || host() != connection) return false;
        locked = true;
        return true;
    }

    public boolean started() {
        return locked;
    }

    /**
     * Connection ids of every seated player, in join order.
     */
    public List<Integer> connections() {
        return new ArrayList<>(seats.keySet());
    }

    /**
     * Name of the player at {@code connection}, null without a seat.
     */
    public String name(int connection) {
        var seat = seats.get(connection);
        return seat == null ? null : seat.name;
    }

    /**
     * Hero of the player at {@code connection}, null without a seat or a hero.
     */
    public HeroClass hero(int connection) {
        var seat = seats.get(connection);
        return seat == null ? null : seat.hero;
    }

    /**
     * The room as {@code connection} sees it: every player in join order, with which of them it is.
     */
    public Protocol.RoomState state(int connection) {
        var state = new Protocol.RoomState();
        int n = seats.size();
        state.names = new String[n];
        state.heroes = new HeroClass[n];
        state.you = -1;
        int i = 0;
        for (var entry : seats.entrySet()) {
            state.names[i] = entry.getValue().name;
            state.heroes[i] = entry.getValue().hero;
            if (entry.getKey() == connection) state.you = i;
            i++;
        }
        state.host = 0;
        state.ready = ready();
        state.started = locked;
        return state;
    }

    /**
     * Connection id of the host, the earliest seated player; -1 when the room is empty.
     */
    private int host() {
        return seats.isEmpty() ? -1 : seats.keySet().iterator().next();
    }

    private static final class Seat {
        final String name;
        HeroClass hero;

        Seat(String name) {
            this.name = name;
        }
    }
}
