package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.net.PlayerNames;
import io.github.asdru22.fridium.net.Protocol;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Who plays, before the game starts: each client takes a seat under a name, then picks a hero no one else has, or
 * drops it again. The host, the first to sit, starts the game once everyone has a hero; from then on the room is
 * locked and turns every newcomer away. Pure rules, no network: the {@link GameServer} sends what changed.
 * Seats are keyed by connection id and kept in join order.
 * <p>
 * A hero of the game whose player is away, such as one from a save or one whose player left, is
 * {@link #reserve reserved} for the player's id in this game: joining with it, under any name, takes its seat with
 * that hero, which cannot be dropped, even after the start; nobody else may pick it.
 */
public final class Room {
    /**
     * Most players a game can hold, however many heroes there are.
     */
    public static final int MAX_PLAYERS = 4;

    private final int capacity;
    /**
     * Makes the id of a new player.
     */
    private final Supplier<String> newIds;
    private final Map<Integer, Seat> seats = new LinkedHashMap<>();
    /**
     * Every hero kept for a player, seated or away, in the order they were reserved.
     */
    private final List<Reservation> reserved = new ArrayList<>();
    private boolean locked;

    /**
     * A room for at most {@code capacity} players.
     */
    public Room(int capacity) {
        this(capacity, () -> UUID.randomUUID().toString());
    }

    /**
     * A room for at most {@code capacity} players, whose new players get ids from {@code newIds}.
     */
    public Room(int capacity, Supplier<String> newIds) {
        if (capacity < 1) throw new IllegalArgumentException("Room for " + capacity + " players");
        this.capacity = capacity;
        this.newIds = newIds;
    }

    /**
     * Players a hosted game takes: one per hero, since no two may play the same one, and at most {@link #MAX_PLAYERS}.
     */
    public static int capacity() {
        return Math.min(MAX_PLAYERS, HeroClass.values().length);
    }

    /**
     * Seats {@code connection} as {@code name}, {@linkplain PlayerNames#clean cleaned}, holding the ids {@code uids}
     * its computer kept for this game: of those no seated player has, one a hero is kept for gets that hero, one kept
     * under the same name first. A new player keeps the first of them no hero is kept for, or gets a new id. Empty if it sat down, or sat already; otherwise why it may not, to tell the player. Names stay unique
     * in a game, away players included, as players tell each other apart by them.
     */
    public Optional<String> join(int connection, List<String> uids, String name) {
        if (seats.containsKey(connection)) return Optional.empty();
        var clean = PlayerNames.clean(name);
        var held = uids == null ? List.<String>of() : uids.stream().filter(id -> id != null && !id.isBlank()
            && seats.values().stream().noneMatch(seat -> seat.uid.equals(id))).toList();
        var kept = claimable(held, clean).orElse(null);
        if (locked && kept == null) return Optional.of("Game already started");
        if (seats.size() >= capacity) return Optional.of("Room is full");
        if (clean.isEmpty()) return Optional.of("Name it with letters or digits");
        boolean taken = seats.values().stream().anyMatch(seat -> seat.name.equalsIgnoreCase(clean))
            || reserved.stream().anyMatch(r -> r != kept && r.owner.name().equalsIgnoreCase(clean));
        if (taken) return Optional.of("Name " + clean + " is taken");
        String uid;
        if (kept != null && kept.owner.uid() != null) uid = kept.owner.uid();
        else uid = held.stream().filter(id -> reserved.stream().noneMatch(r -> id.equals(r.owner.uid()))).findFirst()
            .orElseGet(newIds);
        var seat = new Seat(uid, clean);
        if (kept != null) {
            seat.hero = kept.hero;
            seat.fixed = true;
        }
        seats.put(connection, seat);
        return Optional.empty();
    }

    /**
     * Keeps {@code hero} for the player with id {@code uid}, now called {@code name}, in place of what was kept for it.
     * A null {@code uid} keeps it for whoever joins under that name first, for saves that know no ids.
     */
    public void reserve(String uid, String name, HeroClass hero) {
        var kept = new Reservation(new Owner(uid, name), hero);
        kept(uid, name).ifPresentOrElse(old -> reserved.set(reserved.indexOf(old), kept), () -> reserved.add(kept));
    }

    /**
     * The hero kept for a player holding the free ids {@code held}, called {@code name}: one kept for those ids, under
     * that name first; or one from a save that knew no ids, kept under that name.
     */
    private Optional<Reservation> claimable(List<String> held, String name) {
        var mine = reserved.stream().filter(r -> held.contains(r.owner.uid())).toList();
        return mine.stream().filter(r -> r.owner.name().equalsIgnoreCase(name)).findFirst()
            .or(() -> mine.stream().findFirst())
            .or(() -> reserved.stream().filter(r -> r.owner.uid() == null && r.owner.name().equalsIgnoreCase(name))
                .findFirst());
    }

    private Optional<Reservation> kept(String uid, String name) {
        return Owner.find(reserved, Reservation::owner, uid, name);
    }

    /**
     * Stops keeping a hero for the player with id {@code uid}, called {@code name}. False if none was kept.
     */
    public boolean unreserve(String uid, String name) {
        return kept(uid, name).map(reserved::remove).orElse(false);
    }

    /**
     * Names of the players a hero is kept for who have no seat, in the order they were reserved.
     */
    public List<String> away() {
        return awayHeroes().stream().map(r -> r.owner.name()).toList();
    }

    private List<Reservation> awayHeroes() {
        return reserved.stream().filter(r -> seats.values().stream()
            .noneMatch(seat -> kept(seat.uid, seat.name).filter(k -> k == r).isPresent())).toList();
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
        if (hero != null) for (var r : reserved) if (r.hero == hero) return false;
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
     * Id in this game of the player at {@code connection}, null without a seat. Sent to that player only: whoever has
     * it gets that player's hero.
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
            if (entry.getKey() == connection) {
                state.you = i;
                state.uid = entry.getValue().uid;
            }
            i++;
        }
        state.host = 0;
        state.ready = ready();
        state.started = locked;
        var away = awayHeroes();
        state.away = away.stream().map(r -> r.owner.name()).toArray(String[]::new);
        state.awayHeroes = away.stream().map(Reservation::hero).toArray(HeroClass[]::new);
        return state;
    }

    /**
     * Connection id of the host, the earliest seated player; -1 when the room is empty.
     */
    private int host() {
        return seats.isEmpty() ? -1 : seats.keySet().iterator().next();
    }

    private record Reservation(Owner owner, HeroClass hero) {
    }

    private static final class Seat {
        final String uid, name;
        HeroClass hero;
        /**
         * Whether the hero was kept for this player, so it cannot be dropped or swapped.
         */
        boolean fixed;

        Seat(String uid, String name) {
            this.uid = uid;
            this.name = name;
        }
    }
}
