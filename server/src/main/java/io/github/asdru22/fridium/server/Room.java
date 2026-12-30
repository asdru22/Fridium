package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.net.PlayerNames;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.net.WireVersion;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.strings.Txt;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Who plays, before the game starts: each client takes a seat, then picks a hero no one else has, or drops it again.
 * The host, the first to sit, starts the game once everyone has a hero; from then on the room is locked and turns every
 * newcomer away. Pure rules, no network: the {@link GameServer} sends what changed. Seats are keyed by connection id
 * and kept in join order.
 * <p>
 * Each seat has an id in the game, made from the device id its client sent: that id says whose a hero is. The name is
 * only shown, and may repeat. A hero of the game whose player is away, such as one from a save or one whose player
 * left, is {@link #reserve reserved} for its id: joining with it takes its seat with that hero, which cannot be dropped,
 * even after the start; nobody else may pick it.
 * <p>
 * Once the game is {@link #end over}, everyone still seated may ask to play {@link #again}; when all of them did, the
 * room {@link #reopen reopens} for a new game.
 */
public final class Room {
    /**
     * Most players a game can hold, however many heroes there are.
     */
    public static final int MAX_PLAYERS = 4;

    private final int capacity;
    private final Map<Integer, Seat> seats = new LinkedHashMap<>();
    /**
     * Every hero kept for a player, seated or away, by the player's id, in the order they were reserved.
     */
    private final Map<String, Reservation> reserved = new LinkedHashMap<>();
    private boolean locked;
    /**
     * Whether the game is over: nobody may join any more, not even a player with a kept hero.
     */
    private boolean ended;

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
     * Seats {@code connection} as {@code name}, {@linkplain PlayerNames#clean cleaned}, from the computer with id
     * {@code device}. Its id in the game is {@code device}, or, for a second copy of the game on that computer,
     * {@code device#2}, and so on in join order; one of these a hero is kept for goes first, and that hero is its own.
     * A null or blank {@code device} gets a new id. Empty if it sat down, or sat already; otherwise why it may not, to tell the player.
     */
    public Optional<Txt> join(int connection, String device, String name) {
        if (ended) return Optional.of(Txt.REFUSED_OVER);
        if (seats.containsKey(connection)) return Optional.empty();
        var uid = freeId(device);
        var kept = reserved.get(uid);
        if (locked && kept == null) return Optional.of(Txt.REFUSED_STARTED);
        // A newcomer may not take the seat of an away player's hero: no class would be left for it to pick.
        int taken = kept == null ? seats.size() + awayHeroes().size() : seats.size();
        if (taken >= capacity) return Optional.of(Txt.REFUSED_FULL);
        var clean = PlayerNames.clean(name);
        if (clean.isEmpty()) return Optional.of(Txt.REFUSED_NAME);
        var seat = new Seat(uid, clean);
        if (kept != null) {
            seat.hero = kept.hero;
            seat.fixed = true;
        }
        seats.put(connection, seat);
        return Optional.empty();
    }

    /**
     * Turns away everyone who joins from now on, as the game is over: nothing is ticked any more, so they would stand
     * in a level that never moves.
     */
    public void end() {
        ended = true;
    }

    /**
     * The player at {@code connection} wants to play again. False, changing nothing, if it has no seat, asked already,
     * or the game is not over.
     */
    public boolean again(int connection) {
        var seat = seats.get(connection);
        if (!ended || seat == null || seat.again) return false;
        seat.again = true;
        return true;
    }

    /**
     * Opens the room for a new game, once the last one is over and every seated player asked to play {@link #again}:
     * they keep their seats, but no hero is picked or kept, and newcomers may join. False, changing nothing, otherwise.
     */
    public boolean reopen() {
        if (!ended || seats.isEmpty() || !seats.values().stream().allMatch(seat -> seat.again)) return false;
        ended = false;
        locked = false;
        reserved.clear();
        for (var seat : seats.values()) {
            seat.hero = null;
            seat.fixed = false;
            seat.again = false;
        }
        return true;
    }

    /**
     * The first of {@code device}, {@code device#2}, {@code device#3}... no seated player has: one a hero is kept for if
     * there is any, as its player may have got it while its own dead connection still held the one before.
     */
    private String freeId(String device) {
        if (device == null || device.isBlank()) device = UUID.randomUUID().toString();
        String free = null;
        // There are never more copies than seats.
        for (int copy = 1; copy <= capacity + 1; copy++) {
            var id = copy == 1 ? device : device + "#" + copy;
            if (seated(id)) continue;
            if (reserved.containsKey(id)) return id;
            if (free == null) free = id;
        }
        return free;
    }

    /**
     * Before the start, gives the id {@code uid}, whose seat was just freed, to a player from the same computer who sat
     * down later, with the hero kept for it: most often it is the same player, who came back before its lost connection
     * was found out. Once the game started an id says whose a hero is, and stays.
     */
    private void handOn(String uid) {
        if (locked) return;
        for (var seat : seats.values()) {
            if (!seat.uid.startsWith(uid + "#")) continue;
            // One that has a kept hero of its own is another copy of the game.
            if (seat.fixed) continue;
            seat.uid = uid;
            var kept = reserved.get(uid);
            if (kept != null) {
                seat.hero = kept.hero;
                seat.fixed = true;
            }
            return;
        }
    }

    private boolean seated(String uid) {
        return seats.values().stream().anyMatch(seat -> seat.uid.equals(uid));
    }

    /**
     * Keeps {@code hero} for the player with id {@code uid}, now called {@code name}, in place of what was kept for it.
     */
    public void reserve(String uid, String name, HeroClass hero) {
        reserved.put(uid, new Reservation(name, hero));
    }

    /**
     * Stops keeping a hero for the player with id {@code uid}. False if none was kept.
     */
    public boolean unreserve(String uid) {
        return reserved.remove(uid) != null;
    }

    /**
     * Names of the players a hero is kept for who have no seat, in the order they were reserved.
     */
    public List<String> away() {
        return awayHeroes().stream().map(Reservation::name).toList();
    }

    private List<Reservation> awayHeroes() {
        var away = new ArrayList<Reservation>();
        for (var entry : reserved.entrySet()) if (!seated(entry.getKey())) away.add(entry.getValue());
        return away;
    }

    /**
     * Whether {@code connection} hosts the room.
     */
    public boolean hosts(int connection) {
        return host() == connection;
    }

    /**
     * Gives {@code connection} {@code hero}, or drops its hero when {@code hero} is null. False, changing nothing, if
     * it has no seat, the game started, its hero is {@linkplain #reserve kept} for it, or another player has or is
     * kept that hero.
     */
    public boolean pick(int connection, HeroClass hero) {
        var seat = seats.get(connection);
        if (seat == null || locked || seat.fixed || seat.hero == hero) return false;
        if (hero != null) for (var other : seats.values()) if (other.hero == hero) return false;
        if (hero != null) for (var r : reserved.values()) if (r.hero == hero) return false;
        seat.hero = hero;
        return true;
    }

    /**
     * Frees the seat of {@code connection} and its hero; the next player in join order hosts if it was the host.
     * False if it had none.
     */
    public boolean leave(int connection) {
        var left = seats.remove(connection);
        if (left == null) return false;
        handOn(left.uid);
        return true;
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
     * Id in this game of the player at {@code connection}, null without a seat. Never sent to clients: whoever has it
     * gets that player's hero.
     */
    public String uid(int connection) {
        var seat = seats.get(connection);
        return seat == null ? null : seat.uid;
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
        state.again = (int) seats.values().stream().filter(seat -> seat.again).count();
        var away = awayHeroes();
        state.away = away.stream().map(Reservation::name).toArray(String[]::new);
        state.awayHeroes = away.stream().map(Reservation::hero).toArray(HeroClass[]::new);
        return state;
    }

    /**
     * The game as someone looking for one to join sees it; empty while nobody hosts it yet or once it is over.
     */
    public Optional<Protocol.GameInfo> info() {
        if (ended || seats.isEmpty()) return Optional.empty();
        var info = new Protocol.GameInfo();
        info.version = WireVersion.CURRENT;
        info.host = name(host());
        info.players = seats.size();
        info.capacity = capacity;
        info.started = locked;
        return Optional.of(info);
    }

    /**
     * Connection id of the host, the earliest seated player; -1 when the room is empty.
     */
    private int host() {
        return seats.isEmpty() ? -1 : seats.keySet().iterator().next();
    }

    private record Reservation(String name, HeroClass hero) {
    }

    private static final class Seat {
        String uid;
        final String name;
        HeroClass hero;
        /**
         * Whether the hero was kept for this player, so it cannot be dropped or swapped.
         */
        boolean fixed;
        /**
         * Whether the player asked to play again, once the game is over.
         */
        boolean again;

        Seat(String uid, String name) {
            this.uid = uid;
            this.name = name;
        }
    }
}
