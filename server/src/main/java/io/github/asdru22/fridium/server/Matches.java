package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.Log;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.route.RoomId;
import io.github.asdru22.fridium.net.Outbox;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.server.route.RoomCatalog;
import io.github.asdru22.fridium.strings.Txt;

import java.util.HashMap;
import java.util.Map;
import java.util.SplittableRandom;

/**
 * The level the party plays once the game started: one {@link Match} at a time, as the party always travels together.
 * Crossing a door moves the party into the match of the room of the run the door leads to. Every room of the depth
 * being played keeps its match while the party is elsewhere, untouched and not ticked, so the party finds it as it left
 * it: mobs where they stood with the health they had, loot on the floor. A room not entered yet is built from the
 * party's {@link LevelState} for it, so it goes on from what was done there for good and, after a reload, from what
 * lived and lay there when the game was saved ({@link #capture}). Crossing a main exit drops the kept matches of the
 * rooms left behind for good, as the party forgets them ({@link Party#reached}). A door opens only with every living
 * hero near it, and takes every player along, the dead watchers too; reaching the next depth, not the boss's room
 * behind a campfire room, brings the dead back ({@link Party#reached}). The doors of the level the game starts on
 * (the lobby) lead to the room the party last reached ({@link Party#entry}). A player who joins a started game enters
 * the party's match.
 * <p>
 * A dead player watches its living teammates. The game is over once a match with players in it has no living hero:
 * every player gets the {@link io.github.asdru22.fridium.net.Protocol.GameSummary}, and nothing more is ticked. Tick
 * thread only.
 */
final class Matches {
    private final Outbox outbox;
    private final Party party;
    /**
     * Builds the level of each room of the run, for doors.
     */
    private final RoomCatalog rooms;
    /**
     * The map every player enters first, and its id, null for one only in memory, such as a map being edited.
     */
    private final Level first;
    private final String firstMap;
    private final SplittableRandom rng;
    /**
     * The party's match, null before {@link #start}. Kept while nobody is connected, so a player coming back finds
     * the party where it was.
     */
    private Match match;
    /**
     * The match of every room of the depth being played that the party entered, its own included; none for the level
     * the game starts on, which no door leads back to.
     */
    private final Map<RoomId, Match> kept = new HashMap<>();
    /**
     * Whom fights are made for: every player connected as the party left the first level, dead ones too. The same until
     * the session ends, as no door leads back there.
     */
    private PartySize size;
    private boolean over;

    Matches(Outbox outbox, Party party, Level first, String firstMap, RoomCatalog rooms, SplittableRandom rng) {
        this.outbox = outbox;
        this.party = party;
        this.first = first;
        this.firstMap = firstMap;
        this.rooms = rooms;
        this.rng = rng;
    }

    /**
     * Brings every connected player into the first level.
     */
    void start() {
        size = new PartySize(party.players().size);
        var place = Place.start(first, party.entry(), LevelRules.of(firstMap, party.begun()));
        match = new Match(place, party.levelState(firstMap, place.rules()), size, outbox, rng, party.record());
        for (var entry : party.players()) match.enter(entry.key, entry.value);
        awaitAway();
    }

    /**
     * Brings the player of {@code connection}, who joined a started game, into the party's match.
     */
    void enter(int connection) {
        match.enter(connection, party.players().get(connection));
        awaitAway();
    }

    /**
     * Takes the player of {@code connection}, who left the game, out of the match.
     */
    void leave(int connection) {
        if (match.leave(connection).isPresent()) awaitAway();
    }

    /**
     * Hands a client message about play to the match; false if it is not one, or its player is not in the match. Only
     * the host may use commands.
     */
    boolean handle(int connection, Object message) {
        if (message instanceof Protocol.Command && !party.hosts(connection)) {
            outbox.toOne(connection, Commands.reply(true, Txt.COMMAND_HOST_ONLY));
            return true;
        }
        return match.has(connection) && match.handle(connection, message);
    }

    /**
     * One tick of the match, then what it asked for: the party moved through a door, and the end of the game. Returns
     * whether anyone changed level, died or opened a chest, or a pillar fell, so the game is saved now: closing the game must never undo
     * a death or let a chest be opened twice. Nothing once over.
     */
    boolean tick(float delta) {
        if (over) return false;
        var playing = match;
        playing.tick(delta);
        // The game's length runs only while the party plays a level that counts, so not in the lobby.
        if (playing.rules().recorded()) party.record().tick(delta);
        boolean due = playing.takeSaveDue(), moved = false;
        // The first door opened moves everyone; any other opened in the same tick belonged to the match left behind.
        for (var crossing : playing.takeCrossings()) if (cross(crossing)) {
            moved = true;
            break;
        }
        // Whom the lobby's doors wait for changes only as the party moves, players join or leave, or the host leaves
        // one behind.
        if (moved) awaitAway();
        due |= moved;
        if (!match.isEmpty() && !match.hasLife()) end();
        return due;
    }

    /**
     * Whether the game is over.
     */
    boolean over() {
        return over;
    }

    /**
     * Makes the lobby's doors wait for every away player whose hero lives, as the party gathers there; doors elsewhere
     * never wait.
     */
    void awaitAway() {
        if (match != null && match.rules().awaitsAway()) match.await(party.awaited());
    }

    /**
     * The party's match, null before {@link #start}; for tests and logs.
     */
    Match match() {
        return match;
    }

    /**
     * Keeps what lives and lies in every room of the depth, the party's own included, in the party's
     * {@link LevelState} for it, so the save holds each room whole. Before each save, between ticks.
     */
    void capture() {
        for (var room : kept.values()) room.capture();
    }

    /**
     * Whether the match of {@code room} is kept for the party to come back to; for tests.
     */
    boolean keeps(RoomId room) {
        return kept.containsKey(room);
    }

    /**
     * Moves every player, the dead watchers too, through the door one of them opened, into the room it leads to,
     * arriving on the doors leading back ({@link Place#arrivals}): the room's kept match, else a new one. A room that
     * cannot be built, or a door to the room the party is in, leaves everyone where they are. Returns whether the party
     * moved.
     */
    private boolean cross(Match.Crossing crossing) {
        var from = match;
        if (!from.has(crossing.connection())) return false;
        var to = crossing.to();
        if (to.equals(from.room())) return false;
        if (from.room() == null) size = new PartySize(party.players().size);
        var target = kept.get(to);
        if (target == null) {
            try {
                target = newMatch(to);
            } catch (RuntimeException e) {
                Log.error("Server", "Door to " + to + " leads nowhere", e);
                return false;
            }
            kept.put(to, target);
        }
        party.reached(to);
        // The rooms the party can never come back to are forgotten.
        kept.keySet().removeIf(r -> r.behind(to));
        for (int connection : from.connections())
            target.arrive(connection, from.leave(connection).orElseThrow(), from.room());
        // Nothing of the party stays behind: the room left is as the party left it.
        if (from.room() != null) from.capture();
        match = target;
        Log.info("Server", "The party moved to " + to);
        return true;
    }

    private void end() {
        over = true;
        var summary = party.record().summary();
        summary.depth = party.depth();
        outbox.toAll(summary);
        Log.info("Server", "Game over");
    }

    /**
     * A new match in {@code room}, as the party's {@link LevelState} for it says: built as it was before
     * ({@link Party#pin}) if it still can be, else afresh, dropping that state, kept by tiles of a level gone.
     *
     * @throws RuntimeException if its level cannot be built
     */
    private Match newMatch(RoomId room) {
        var built = rooms.build(party.request(room), party.pin(room));
        party.built(room, built.pin());
        var place = Place.room(room, built.level(), party.route(room.depth()));
        return new Match(place, party.levelState(room), size, outbox, rng, party.record());
    }
}
