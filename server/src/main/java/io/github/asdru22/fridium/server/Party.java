package io.github.asdru22.fridium.server;

import com.badlogic.gdx.utils.IntMap;
import io.github.asdru22.fridium.content.route.RoomId;
import io.github.asdru22.fridium.random.Seeds;
import io.github.asdru22.fridium.Log;
import io.github.asdru22.fridium.server.route.RoomRequest;
import io.github.asdru22.fridium.server.route.Route;
import io.github.asdru22.fridium.server.save.GameSave;
import io.github.asdru22.fridium.server.save.GameSave.SavedRoomId;
import io.github.asdru22.fridium.server.save.SaveStore;
import io.github.asdru22.fridium.server.save.SavedTotals;
import io.github.asdru22.fridium.server.start.HeroPreset;
import io.github.asdru22.fridium.server.start.HeroStart;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.LongSupplier;

/**
 * Every hero of one game, whether its player is connected or away, what they did in each room, and the game's save.
 * A hero belongs to its player's id in the game ({@link Room#join}): a player who leaves, or one coming back to a saved
 * game, gets the same hero by joining from the same computer, whatever it is called now, as the {@link Room} keeps the
 * hero for that id. The doors of the lobby wait for every away player whose hero lives
 * ({@link #awaited}); the host may leave one behind instead. Pure rules and the save, no network: the
 * {@link GameServer} sends what changed. Tick thread only.
 */
final class Party {
    private final Room room;
    /**
     * The start of every new hero, or null for {@link HeroStart#basic}.
     */
    private final HeroPreset preset;
    private final GameRecord record;
    /**
     * Connected players by connection id, shared with each {@link Match}.
     */
    private final IntMap<Player> players = new IntMap<>();
    /**
     * Every hero of the game by its player's id, in the order they first joined.
     */
    private final Map<String, Player> heroes = new LinkedHashMap<>();
    /**
     * What was done in each room, made when first entered.
     */
    private final Map<RoomId, LevelState> rooms = new HashMap<>();
    /**
     * Decides every roll that must come out the same when the party comes back to a level.
     */
    private final long seed;
    private final LongSupplier clock;
    /**
     * Where the game is saved, or null for a game never saved (a playtest, a preset) or one that is over.
     */
    private SaveStore store;
    private final String id;
    private final long created;
    /**
     * The room the party last reached, or null while it never left the lobby: the lobby's door leads back there. One
     * for the whole party, as it travels together.
     */
    private RoomId current;
    private boolean restored;

    private Party(Room room, HeroPreset preset, GameRecord record, SaveStore store, String id, long created,
                  long seed, LongSupplier clock) {
        this.room = room;
        this.preset = preset;
        this.record = record;
        this.store = store;
        this.id = id;
        this.created = created;
        this.seed = seed;
        this.clock = clock;
    }

    /**
     * A new game whose heroes start from {@code preset}, or basic when it is null, saved in {@code store} as
     * {@code id}, or never when {@code store} is null. Its levels follow from {@code seed}.
     */
    static Party fresh(Room room, HeroPreset preset, SaveStore store, String id, long seed, LongSupplier clock) {
        return new Party(room, preset, new GameRecord(), store, id, clock.getAsLong(), seed, clock);
    }

    /**
     * The game {@code save} kept, going on being saved in {@code store}: every saved hero is kept in {@code room} for
     * its player, and the record goes on from the saved totals.
     *
     * @throws IllegalArgumentException if the save is from another version, has a hero with no player id, or names a
     *                                  skill, item, enchantment or effect that does not exist
     */
    static Party restore(Room room, SaveStore store, GameSave save, LongSupplier clock) {
        // Newer ones too: what this version does not know of them would be gone with the next save.
        if (save.version != GameSave.VERSION)
            throw new IllegalArgumentException("made by another version of the game");
        var totals = new ArrayList<GameRecord.Saved>();
        for (var h : save.heroes) {
            if (h.uid == null || h.uid.isBlank()) throw new IllegalArgumentException("hero " + h.name + " has no id");
            if (h.totals != null) totals.add(new GameRecord.Saved(h.uid, h.totals.toSummary()));
        }
        long seed = save.seed;
        var party = new Party(room, null, GameRecord.restore(save.seconds, totals), store, save.id, save.created, seed,
            clock);
        for (var r : save.rooms) {
            var id = SavedRoomId.toRoom(r.room);
            party.rooms.put(id, LevelState.restore(id.seed(seed), r));
        }
        party.current = save.room == null ? null : SavedRoomId.toRoom(save.room);
        party.restored = true;
        for (var h : save.heroes) {
            var grave = h.grave == null ? null
                : new Grave(h.grave.room == null ? null : SavedRoomId.toRoom(h.grave.room), h.grave.f, h.grave.g,
                h.grave.h);
            var player = new Player(h.uid, h.name, HeroSheet.of(h.sheet.toStart()), grave);
            player.respawning = h.respawning && !player.dead();
            if (h.vitals != null && !player.dead() && !player.respawning) player.vitals = h.vitals.checked();
            party.heroes.put(h.uid, player);
            room.reserve(h.uid, h.name, player.sheet.kind());
        }
        return party;
    }

    /**
     * Connected players by connection id, for each {@link Match}.
     */
    IntMap<Player> players() {
        return players;
    }

    /**
     * Whether the run began: the party left the lobby for a room. A saved game that never did is still a new one when it
     * is loaded, as every game is saved from its start.
     */
    boolean begun() {
        return current != null;
    }

    /**
     * What there is on the level the game starts on, loaded from the map with id {@code map} (null for one only in
     * memory), which is no room of the run: nothing leads back to it, so it keeps nothing, and each call gives an
     * untouched one. One {@code rules} spend once the run {@link #begun}, the lobby's, is empty from then on.
     */
    LevelState levelState(String map, LevelRules rules) {
        if (rules.spentOnceBegun() && begun()) return LevelState.spent(seed);
        return new LevelState(Seeds.of(seed, map));
    }

    /**
     * What was done so far in {@code room}, whose rolls follow from {@link RoomId#seed}.
     */
    LevelState levelState(RoomId room) {
        return rooms.computeIfAbsent(room, r -> new LevelState(r.seed(seed)));
    }

    /**
     * The route of {@code depth}, from the game's seed.
     */
    Route route(int depth) {
        return Route.of(seed, depth);
    }

    /**
     * What a room source is asked for to build {@code room}.
     */
    RoomRequest request(RoomId room) {
        return RoomRequest.of(room, route(room.depth()), seed);
    }

    /**
     * What built {@code room} when the party was last in it ({@link io.github.asdru22.fridium.server.route.BuiltRoom#pin}),
     * or null for a room not built yet.
     */
    String pin(RoomId room) {
        var state = rooms.get(room);
        return state == null ? null : state.pin();
    }

    /**
     * {@code room} was built as {@code pin} says. If it was built otherwise before (its map changed or went, or the
     * generator changed), what was kept of it is dropped, as its tiles name other things now.
     */
    void built(RoomId room, String pin) {
        var was = pin(room);
        if (was != null && !was.equals(pin)) {
            rooms.remove(room);
            Log.info("Server", "Room " + room + " was " + was + " and is now " + pin + ": what was kept of it is dropped");
        }
        levelState(room).pin(pin);
    }

    /**
     * Depth of the room the party last reached, 0 while it never left the lobby.
     */
    int depth() {
        return current == null ? 0 : current.depth();
    }

    /**
     * Where the doors of the level the game starts on lead: the room the party last reached, else the first spine
     * room.
     */
    RoomId entry() {
        return current == null ? RoomId.spine(1) : current;
    }

    GameRecord record() {
        return record;
    }

    /**
     * Whether the player of {@code connection} hosts the game.
     */
    boolean hosts(int connection) {
        return room.hosts(connection);
    }

    /**
     * Whether the host may start: in a saved game, someone seated must have a living hero or a new one.
     */
    boolean canStart() {
        if (!restored) return true;
        for (int connection : room.connections()) {
            var hero = heroes.get(room.uid(connection));
            if (hero == null || !hero.dead()) return true;
        }
        return false;
    }

    /**
     * Gives the seated player of {@code connection} its hero: the one kept for its id, or a new one of the class it
     * picked. From then on the room keeps that hero for the id, so the player can come back to it.
     */
    Player bind(int connection) {
        var name = room.name(connection);
        var uid = room.uid(connection);
        var player = heroes.computeIfAbsent(uid, id -> {
            var hero = room.hero(connection);
            return new Player(id, name, HeroSheet.of(preset == null ? HeroStart.basic(hero) : preset.startFor(hero)));
        });
        // It may come back under another name.
        player.name = name;
        room.reserve(uid, name, player.sheet.kind());
        players.put(connection, player);
        record.join(connection, uid, name, player.sheet.kind(), player.sheet.progress().level());
        return player;
    }

    /**
     * Takes away the connected player of {@code connection}, whose hero stays in the game; empty if it had none.
     */
    Optional<Player> leave(int connection) {
        return Optional.ofNullable(players.remove(connection));
    }

    /**
     * Names of the away players whose heroes live, in the order they first joined: the lobby's doors wait for them.
     */
    List<String> awaited() {
        return awaitedPlayers().stream().map(player -> player.name).toList();
    }

    private List<Player> awaitedPlayers() {
        var away = new ArrayList<Player>();
        for (var player : heroes.values()) if (!player.dead() && !connected(player)) away.add(player);
        return away;
    }

    /**
     * Takes the hero of the away player at {@code index} of {@link #awaited}, called {@code name}, out of the game and
     * its save. False if that player is not there under that name, as the list changed since the host saw it.
     */
    boolean leaveBehind(int index, String name) {
        var away = awaitedPlayers();
        if (index < 0 || index >= away.size() || !away.get(index).name.equals(name)) return false;
        var player = away.get(index);
        heroes.remove(player.uid);
        room.unreserve(player.uid);
        return true;
    }

    /**
     * The party reached {@code room}. Every room it can never come back to ({@link RoomId#behind}: those of the depths
     * before, and the campfire room once it is in the boss's) is forgotten, so neither the party nor the save holds more
     * than the rest of the depth being played. Reaching a deeper depth also clears every grave of the depths left
     * behind: its hero, its player connected or away, comes back when the player next enters a level
     * ({@link Player#respawning}). The way from the campfire room to the boss's does not: it stays in the depth, and
     * neither the campfire nor the door before the boss gives a life back, so whoever is dead there is so until the
     * depth is done.
     */
    void reached(RoomId room) {
        for (var player : heroes.values()) if (player.dead() && graveDepth(player.grave, room) < room.depth()) {
            player.grave = null;
            // A hero back from death starts afresh: no cooldowns or effects from before.
            player.vitals = null;
            player.respawning = true;
        }
        rooms.keySet().removeIf(r -> r.behind(room));
        current = room;
        levelState(room);
    }

    /**
     * The depth of {@code grave}; one on a level that is no room, such as a playtested map, counts as of the depth the
     * party is leaving on its way to {@code next}.
     */
    private int graveDepth(Grave grave, RoomId next) {
        if (grave.room() != null) return grave.room().depth();
        return current == null ? next.depth() : current.depth();
    }

    /**
     * Writes the save, if the game is saved.
     */
    void save() {
        if (store != null) store.save(toSave());
    }

    /**
     * The game is over: its save is deleted and nothing more is saved.
     */
    void over() {
        var last = store;
        store = null;
        if (last != null) last.delete(id);
    }

    /**
     * The game as a save keeps it now.
     */
    GameSave toSave() {
        var save = new GameSave();
        save.id = id;
        save.created = created;
        save.played = clock.getAsLong();
        save.room = current == null ? null : SavedRoomId.of(current);
        save.seed = seed;
        // Untouched rooms too: a room keeps its seed, so a living mob stays the same mob.
        save.rooms = rooms.entrySet().stream().map(e -> e.getValue().toSave(e.getKey()))
            .toArray(GameSave.SavedRoom[]::new);
        save.seconds = record.seconds();
        save.heroes = heroes.values().stream().map(this::saved).toArray(GameSave.SavedHero[]::new);
        return save;
    }

    private GameSave.SavedHero saved(Player player) {
        var h = new GameSave.SavedHero();
        h.uid = player.uid;
        h.name = player.name;
        h.sheet = player.sheet.toData();
        h.totals = SavedTotals.of(record.totals(player.uid));
        h.vitals = player.vitalsNow();
        h.respawning = player.respawning;
        if (player.grave != null) {
            h.grave = new GameSave.SavedGrave();
            h.grave.room = player.grave.room() == null ? null : SavedRoomId.of(player.grave.room());
            h.grave.f = player.grave.f();
            h.grave.g = player.grave.g();
            h.grave.h = player.grave.h();
        }
        return h;
    }

    private boolean connected(Player player) {
        for (var p : players.values()) if (p == player) return true;
        return false;
    }
}
