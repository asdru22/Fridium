package io.github.asdru22.fridium.server;

import com.badlogic.gdx.utils.IntMap;
import io.github.asdru22.fridium.level.MapFiles;
import io.github.asdru22.fridium.random.Seeds;
import io.github.asdru22.fridium.server.save.GameSave;
import io.github.asdru22.fridium.server.save.SaveStore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.LongSupplier;

/**
 * Every hero of one game, whether its player is connected or away, what they did on each level, and the game's save.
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
     * What was done on each level, by map id (null for a map only in memory), made when first entered.
     */
    private final Map<String, LevelState> levels = new HashMap<>();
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
     * The last map the host reached outside the lobby, or null: kept apart from the host's {@link Player#level}, as
     * the host may be away, or another player may host a saved game.
     */
    private String level;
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
     * @throws IllegalArgumentException if the save is from an older version, has a hero with no player id, or names a
     *                                  skill, item, enchantment or effect that does not exist
     */
    static Party restore(Room room, SaveStore store, GameSave save, LongSupplier clock) {
        if (save.version < GameSave.VERSION)
            throw new IllegalArgumentException("made by an older version of the game");
        var totals = new ArrayList<GameRecord.Saved>();
        for (var h : save.heroes) {
            if (h.uid == null || h.uid.isBlank()) throw new IllegalArgumentException("hero " + h.name + " has no id");
            if (h.totals != null) totals.add(new GameRecord.Saved(h.uid, h.totals));
        }
        long seed = save.seed;
        var party = new Party(room, null, GameRecord.restore(save.seconds, totals), store, save.id, save.created, seed,
            clock);
        for (var l : save.levels) party.levels.put(l.map, LevelState.restore(Seeds.of(seed, l.map), l));
        party.level = save.level;
        party.restored = true;
        for (var h : save.heroes) {
            var grave = h.grave == null ? null : new Grave(h.grave.map, h.grave.f, h.grave.g, h.grave.h);
            var player = new Player(h.uid, h.name, HeroSheet.of(h.sheet.toStart()), grave);
            player.level = h.level;
            if (h.vitals != null && !player.dead()) player.vitals = h.vitals.checked();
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
     * Whether the run began: someone left the lobby for a level, or the game was saved before.
     */
    boolean begun() {
        return restored || heroes.values().stream().anyMatch(p -> p.level != null);
    }

    /**
     * What was done so far on the map with id {@code map}. The lobby keeps nothing: each call gives an untouched one,
     * empty once the run {@link #begun}.
     */
    LevelState levelState(String map) {
        if (MapFiles.LOBBY.equals(map)) return begun() ? LevelState.spent(seed) : new LevelState(Seeds.of(seed, map));
        return levels.computeIfAbsent(map, m -> new LevelState(Seeds.of(seed, m)));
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
     * The host's player; empty while the host is not connected.
     */
    Optional<Player> host() {
        for (IntMap.Entry<Player> entry : new IntMap.Entries<Player>(players))
            if (room.hosts(entry.key)) return Optional.of(entry.value);
        return Optional.empty();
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
     * Where a door leading to {@code to} takes its player: from the lobby, back to the last level the host reached, if
     * any.
     */
    String destination(String to, boolean fromLobby) {
        if (!fromLobby) return to;
        return host().map(host -> host.level).or(() -> Optional.ofNullable(level)).orElse(to);
    }

    /**
     * {@code player} reached the map {@code map}; the lobby is not a level to come back to.
     */
    void reached(Player player, String map) {
        if (MapFiles.LOBBY.equals(map)) return;
        player.level = map;
        if (host().filter(host -> host == player).isPresent()) level = map;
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
        if (store != null) store.delete(id);
        store = null;
    }

    /**
     * The game as a save keeps it now.
     */
    GameSave toSave() {
        var save = new GameSave();
        save.id = id;
        save.created = created;
        save.played = clock.getAsLong();
        save.level = level;
        save.seed = seed;
        save.levels = levels.entrySet().stream().filter(e -> !e.getValue().untouched())
            .map(e -> e.getValue().toSave(e.getKey())).toArray(GameSave.SavedLevel[]::new);
        save.seconds = record.seconds();
        save.heroes = heroes.values().stream().map(this::saved).toArray(GameSave.SavedHero[]::new);
        return save;
    }

    private GameSave.SavedHero saved(Player player) {
        var h = new GameSave.SavedHero();
        h.uid = player.uid;
        h.name = player.name;
        h.sheet = player.sheet.toData();
        h.totals = record.totals(player.uid);
        h.level = player.level;
        h.vitals = player.vitalsNow();
        if (player.grave != null) {
            h.grave = new GameSave.SavedGrave();
            h.grave.map = player.grave.map();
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
