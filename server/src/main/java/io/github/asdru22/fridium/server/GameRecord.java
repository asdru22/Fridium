package io.github.asdru22.fridium.server;

import com.badlogic.gdx.utils.IntMap;
import io.github.asdru22.fridium.combat.CombatRecord;
import io.github.asdru22.fridium.net.AwardKind;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.progression.HeroClass;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Server side: the statistics of one game, kept per player by connection id. It outlives each {@link Match}, like
 * {@link Player}, and keeps players who left, so the summary still counts what they did. The few places that decide
 * each fact report it here ({@link io.github.asdru22.fridium.combat.HitResolver}, the healing, mana spent, kills,
 * deaths, XP and coins); who leads what is decided only in {@link #summary}. Facts about a connection that never {@link #join}ed are
 * ignored. Tick thread only.
 */
final class GameRecord implements CombatRecord {
    /**
     * Each player's totals by connection id, in the order they joined.
     */
    private final IntMap<Seat> seats = new IntMap<>();
    private final List<Seat> order = new ArrayList<>();
    /**
     * Seconds the game has lasted outside the lobby.
     */
    private float seconds;

    /**
     * A record going on from {@code seconds} of play and the totals of each player so far, as a save kept them. The
     * players are bound to connections again as they {@link #join}.
     */
    static GameRecord restore(float seconds, List<Saved> totals) {
        var record = new GameRecord();
        record.seconds = seconds;
        for (var t : totals) record.order.add(Seat.of(t.uid, t.totals));
        return record;
    }

    /**
     * Seats the player of {@code connection}, with id {@code uid} and called {@code name}, playing {@code hero} from
     * {@code level}. A player the record knows by its id goes on with its totals, under its new name.
     */
    void join(int connection, String uid, String name, HeroClass hero, int level) {
        var seat = seat(uid).orElseGet(() -> {
            var added = new Seat(uid, hero, level);
            order.add(added);
            return added;
        });
        seat.name = name;
        seats.put(connection, seat);
    }

    private Optional<Seat> seat(String uid) {
        return order.stream().filter(s -> s.uid.equals(uid)).findFirst();
    }

    /**
     * The totals of the player with id {@code uid}, or null if it never joined.
     */
    Protocol.PlayerSummary totals(String uid) {
        return seat(uid).map(Seat::summary).orElse(null);
    }

    /**
     * Seconds the game has lasted outside the lobby.
     */
    float seconds() {
        return seconds;
    }

    @Override
    public void damageDealt(int connection, double amount) {
        var seat = seats.get(connection);
        if (seat != null) seat.damageDealt += amount;
    }

    @Override
    public void damageTaken(int connection, double amount) {
        var seat = seats.get(connection);
        if (seat != null) seat.damageTaken += amount;
    }

    @Override
    public void healed(int connection, double amount) {
        var seat = seats.get(connection);
        if (seat != null) seat.healed += amount;
    }

    /**
     * The player of {@code connection} dealt the largest share of a mob that died.
     */
    void kill(int connection) {
        var seat = seats.get(connection);
        if (seat != null) seat.kills++;
    }

    /**
     * The hero of {@code connection} died.
     */
    void death(int connection) {
        var seat = seats.get(connection);
        if (seat != null) seat.deaths++;
    }

    @Override
    public void manaSpent(int connection, double amount) {
        var seat = seats.get(connection);
        if (seat != null) seat.manaSpent += amount;
    }

    /**
     * The hero of {@code connection} cast an ability, paying {@code mana}.
     */
    void abilityUsed(int connection, double mana) {
        var seat = seats.get(connection);
        if (seat == null) return;
        seat.abilities++;
        manaSpent(connection, mana);
    }

    void coins(int connection, int amount) {
        var seat = seats.get(connection);
        if (seat != null) seat.coins += amount;
    }

    void xp(int connection, int amount) {
        var seat = seats.get(connection);
        if (seat != null) seat.xp += amount;
    }

    /**
     * The player of {@code connection} is now at {@code level}.
     */
    void level(int connection, int level) {
        var seat = seats.get(connection);
        if (seat != null) seat.level = level;
    }

    /**
     * {@code delta} seconds of play outside the lobby passed.
     */
    void tick(float delta) {
        seconds += delta;
    }

    /**
     * Every player's totals, and the leaders of each {@link AwardKind}: all who share the highest score, none when it
     * is not above 0.
     */
    Protocol.GameSummary summary() {
        var summary = new Protocol.GameSummary();
        summary.seconds = seconds;
        summary.players = new Protocol.PlayerSummary[order.size()];
        for (int i = 0; i < order.size(); i++) summary.players[i] = order.get(i).summary();
        var kinds = AwardKind.values();
        summary.awards = new Protocol.Award[kinds.length];
        for (int i = 0; i < kinds.length; i++) summary.awards[i] = award(kinds[i], summary.players);
        return summary;
    }

    private static Protocol.Award award(AwardKind kind, Protocol.PlayerSummary[] players) {
        double best = 0;
        for (var player : players) best = Math.max(best, kind.of(player));
        var winners = new ArrayList<Integer>();
        if (best > 0) for (int i = 0; i < players.length; i++) if (kind.of(players[i]) == best) winners.add(i);
        var award = new Protocol.Award();
        award.kind = kind;
        award.value = (float) best;
        award.winners = winners.stream().mapToInt(Integer::intValue).toArray();
        return award;
    }

    /**
     * The totals a save kept of the player with id {@code uid}.
     */
    record Saved(String uid, Protocol.PlayerSummary totals) {
    }

    /**
     * One player's totals so far.
     */
    private static final class Seat {
        final String uid;
        String name;
        final HeroClass hero;
        int level;
        double damageDealt, damageTaken, healed, manaSpent;
        int kills, deaths, coins, xp, abilities;

        Seat(String uid, HeroClass hero, int level) {
            this.uid = uid;
            this.hero = hero;
            this.level = level;
        }

        static Seat of(String uid, Protocol.PlayerSummary s) {
            var seat = new Seat(uid, s.hero, s.level);
            seat.name = s.name;
            seat.damageDealt = s.damageDealt;
            seat.damageTaken = s.damageTaken;
            seat.healed = s.healed;
            seat.kills = s.kills;
            seat.deaths = s.deaths;
            seat.coins = s.coins;
            seat.xp = s.xp;
            seat.abilities = s.abilities;
            seat.manaSpent = s.manaSpent;
            return seat;
        }

        Protocol.PlayerSummary summary() {
            var s = new Protocol.PlayerSummary();
            s.name = name;
            s.hero = hero;
            s.level = level;
            s.damageDealt = (float) damageDealt;
            s.damageTaken = (float) damageTaken;
            s.healed = (float) healed;
            s.kills = kills;
            s.deaths = deaths;
            s.coins = coins;
            s.xp = xp;
            s.abilities = abilities;
            s.manaSpent = (float) manaSpent;
            return s;
        }
    }
}
