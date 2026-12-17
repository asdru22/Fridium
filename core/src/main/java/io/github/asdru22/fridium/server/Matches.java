package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.Log;
import io.github.asdru22.fridium.level.MapFiles;
import io.github.asdru22.fridium.net.Outbox;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.SplittableRandom;
import java.util.function.Function;

/**
 * Every level in play once the game started: one {@link Match} per map with players in it, made when the first player
 * enters and dropped once the last one leaves. What was done there for good stays in the party's {@link LevelState}, so
 * the next match on that map goes on from it. Each player is in
 * exactly one match and goes through doors on its own; only the lobby's door, which only the host opens, takes every
 * player in the lobby along, to the host's last level ({@link Party#destination}).
 * <p>
 * A dead player watches a living teammate in its match; once nobody lives there it moves to a match where someone
 * does. The game is over once no match has a living hero: every player gets the {@link
 * io.github.asdru22.fridium.net.Protocol.GameSummary}, and nothing more is ticked. Tick thread only.
 */
final class Matches {
    private final Outbox outbox;
    private final Party party;
    /**
     * Loads a map by id, for doors.
     */
    private final Function<String, Level> maps;
    /**
     * The map every player enters first, and its id, null for one only in memory, such as a map being edited.
     */
    private final Level first;
    private final String firstMap;
    private final SplittableRandom rng;
    /**
     * Matches by map id; the key of {@link #first} may be null.
     */
    private final Map<String, Match> matches = new HashMap<>();
    private boolean over;

    Matches(Outbox outbox, Party party, Level first, String firstMap, Function<String, Level> maps,
            SplittableRandom rng) {
        this.outbox = outbox;
        this.party = party;
        this.first = first;
        this.firstMap = firstMap;
        this.maps = maps;
        this.rng = rng;
    }

    /**
     * Brings every connected player into the first level.
     */
    void start() {
        var match = matchFor(firstMap);
        for (var entry : party.players()) match.enter(entry.key, entry.value);
        awaitAway();
    }

    /**
     * Brings the player of {@code connection}, who joined a started game, into the lobby, from where its own door leads
     * back to its level. Without a lobby (a playtest), back to the map it was on, or to the host's, or to the first
     * level for a new player; to the first level too if that map cannot be loaded.
     */
    void enter(int connection) {
        var player = party.players().get(connection);
        var map = MapFiles.LOBBY.equals(firstMap) ? firstMap : Optional.ofNullable(player.map)
            .or(() -> party.host().filter(host -> host != player).map(host -> host.map))
            .orElse(firstMap);
        Match match;
        try {
            match = matchFor(map);
        } catch (RuntimeException e) {
            Log.error("Server", "Map " + map + " cannot be loaded", e);
            match = matchFor(firstMap);
        }
        match.enter(connection, player);
        awaitAway();
    }

    /**
     * Takes the player of {@code connection}, who left the game, out of its match.
     */
    void leave(int connection) {
        matchOf(connection).ifPresent(match -> {
            match.leave(connection);
            dropEmpty();
            awaitAway();
        });
    }

    /**
     * Hands a client message about play to the match of its player; false if it is not one, or the player is in none.
     */
    boolean handle(int connection, Object message) {
        return matchOf(connection).map(match -> match.handle(connection, message)).orElse(false);
    }

    /**
     * One tick of every match, then what it asked for: moves through doors, dead players sent where someone lives, and
     * the end of the game. Returns whether anyone changed level, died or opened a chest, so the game is saved now:
     * closing the game must never undo a death or let a chest be opened twice. Nothing once over.
     */
    boolean tick(float delta) {
        if (over) return false;
        var playing = List.copyOf(matches.values());
        for (var match : playing) match.tick(delta);
        // The lobby's record is thrown away, so the game's length runs only while someone is out of the lobby.
        if (playing.stream().anyMatch(m -> !m.lobby())) party.record().tick(delta);
        boolean due = false;
        for (var match : playing) due |= match.takeSaveDue();
        for (var match : playing)
            for (var crossing : match.takeCrossings()) due |= cross(match, crossing);
        moveWatchers();
        dropEmpty();
        awaitAway();
        if (!matches.isEmpty() && matches.values().stream().noneMatch(Match::hasLife)) end();
        return due;
    }

    /**
     * Whether the game is over.
     */
    boolean over() {
        return over;
    }

    /**
     * Makes the lobby's doors wait for every away player whose hero lives while the party gathers there; doors elsewhere,
     * and the lobby's own doors once someone plays a level, never wait.
     */
    void awaitAway() {
        var lobby = matches.get(MapFiles.LOBBY);
        if (lobby != null) lobby.await(playing() ? List.of() : party.awaited());
    }

    /**
     * Whether someone is on a level other than the lobby. Until then the party gathers in the lobby, whose door only
     * the host opens, for everyone; after, a player in the lobby came back to the game, and opens it for itself.
     */
    private boolean playing() {
        return matches.values().stream().anyMatch(match -> !match.lobby());
    }

    /**
     * Ids of the maps in play, for tests and logs.
     */
    List<String> maps() {
        return new ArrayList<>(matches.keySet());
    }

    /**
     * The match the player of {@code connection} is in, if any.
     */
    Optional<Match> matchOf(int connection) {
        return matches.values().stream().filter(match -> match.has(connection)).findFirst();
    }

    /**
     * Moves who went through a door: from the lobby while the party gathers, everyone in it, to the host's last level;
     * from the lobby while others play, the player who came back, to its own last level; elsewhere, only the player
     * who opened it.
     */
    private boolean cross(Match from, Match.Crossing crossing) {
        if (!from.has(crossing.connection())) return false;
        if (!from.lobby()) return move(crossing.connection(), from, crossing.to());
        if (playing()) {
            var player = party.players().get(crossing.connection());
            var to = player.level != null ? player.level : party.destination(crossing.to(), true);
            return move(crossing.connection(), from, to);
        }
        var to = party.destination(crossing.to(), true);
        boolean moved = false;
        for (int connection : from.connections()) moved |= move(connection, from, to);
        return moved;
    }

    /**
     * Moves the player of {@code connection} from {@code from} to the map with id {@code to}, arriving on a door
     * there ({@link Level#arrivals}). A map that cannot be loaded leaves the player where it is.
     */
    private boolean move(int connection, Match from, String to) {
        Match target;
        try {
            target = matchFor(to);
        } catch (RuntimeException e) {
            Log.error("Server", "Door to " + to + " leads nowhere", e);
            return false;
        }
        if (target == from) return false;
        var player = from.leave(connection).orElseThrow();
        party.reached(player, to);
        target.arrive(connection, player, from.map());
        Log.info("Server", player.name + " moved to " + to);
        return true;
    }

    /**
     * Sends the players of every match where nobody lives any more, dead ones watching, to a match where someone does.
     */
    private void moveWatchers() {
        matches.values().stream().filter(Match::hasLife).findFirst().ifPresent(living -> {
            for (var match : List.copyOf(matches.values())) {
                if (match.hasLife() || match.isEmpty()) continue;
                for (int connection : match.connections())
                    living.enter(connection, match.leave(connection).orElseThrow());
            }
        });
    }

    private void end() {
        over = true;
        outbox.toAll(party.record().summary());
        Log.info("Server", "Game over");
    }

    private void dropEmpty() {
        matches.values().removeIf(Match::isEmpty);
    }

    /**
     * The match on the map with id {@code map}, made if nobody is there yet.
     *
     * @throws RuntimeException if the map cannot be loaded
     */
    private Match matchFor(String map) {
        return matches.computeIfAbsent(map, this::newMatch);
    }

    private Match newMatch(String map) {
        var level = Objects.equals(map, firstMap) ? first : maps.apply(map);
        boolean lobby = MapFiles.LOBBY.equals(map);
        // Anyone opens the doors of a level; the lobby's door moves everyone while the party gathers, so then only the
        // host opens it.
        return new Match(map, level, party.levelState(map), outbox, rng, party.record(), lobby,
            lobby ? connection -> playing() || party.hosts(connection) : connection -> true);
    }
}
