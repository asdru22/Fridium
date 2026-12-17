package io.github.asdru22.fridium.server;

import com.badlogic.gdx.utils.IntMap;
import io.github.asdru22.fridium.level.MapFiles;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.server.save.GameSave;
import io.github.asdru22.fridium.server.save.SaveStore;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.LongSupplier;

/**
 * Every hero of one game, whether its player is connected or away, and the game's save. A hero belongs to its player's
 * name: a player who leaves, or one coming back to a saved game, gets the same hero by joining under that name again,
 * which the {@link Room} keeps for it. The doors of the lobby wait for every away player whose hero lives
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
     * Every hero of the game by its player's lower-case name, in the order they first joined.
     */
    private final Map<String, Player> heroes = new LinkedHashMap<>();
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
                  LongSupplier clock) {
        this.room = room;
        this.preset = preset;
        this.record = record;
        this.store = store;
        this.id = id;
        this.created = created;
        this.clock = clock;
    }

    /**
     * A new game whose heroes start from {@code preset}, or basic when it is null, saved in {@code store} as
     * {@code id}, or never when {@code store} is null.
     */
    static Party fresh(Room room, HeroPreset preset, SaveStore store, String id, LongSupplier clock) {
        return new Party(room, preset, new GameRecord(), store, id, clock.getAsLong(), clock);
    }

    /**
     * The game {@code save} kept, going on being saved in {@code store}: every saved hero is kept in {@code room} for
     * its player, and the record goes on from the saved totals.
     *
     * @throws IllegalArgumentException if a hero of the save names a skill, item or enchantment that does not exist
     */
    static Party restore(Room room, SaveStore store, GameSave save, LongSupplier clock) {
        var totals = new ArrayList<Protocol.PlayerSummary>();
        for (var h : save.heroes) if (h.totals != null) totals.add(h.totals);
        var party = new Party(room, null, GameRecord.restore(save.seconds, totals), store, save.id, save.created, clock);
        party.level = save.level;
        party.restored = true;
        for (var h : save.heroes) {
            var grave = h.grave == null ? null : new Grave(h.grave.map, h.grave.f, h.grave.g, h.grave.h);
            var player = new Player(h.name, HeroSheet.of(h.sheet.toStart()), grave);
            // Saves before players went through doors on their own kept only the party's level.
            player.level = h.level != null || save.version >= 2 ? h.level : save.level;
            party.heroes.put(key(h.name), player);
            room.reserve(h.name, player.sheet.kind());
        }
        return party;
    }

    /**
     * Connected players by connection id, for each {@link Match}.
     */
    IntMap<Player> players() {
        return players;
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
            var hero = heroes.get(key(room.name(connection)));
            if (hero == null || !hero.dead()) return true;
        }
        return false;
    }

    /**
     * Gives the seated player of {@code connection} its hero: the one kept under its name, or a new one of the class it
     * picked. From then on the room keeps that hero for the name, so the player can come back to it.
     */
    Player bind(int connection) {
        var name = room.name(connection);
        var player = heroes.get(key(name));
        if (player == null) {
            var hero = room.hero(connection);
            player = new Player(name, HeroSheet.of(preset == null ? HeroStart.basic(hero) : preset.startFor(hero)));
            heroes.put(key(name), player);
            room.reserve(name, hero);
        }
        players.put(connection, player);
        record.join(connection, name, player.sheet.kind(), player.sheet.progress().level());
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
        var away = new ArrayList<String>();
        for (var player : heroes.values()) if (!player.dead() && !connected(player)) away.add(player.name);
        return away;
    }

    /**
     * Takes the hero of the away player called {@code name} out of the game and its save. False if no such player is
     * away.
     */
    boolean leaveBehind(String name) {
        var player = heroes.get(key(name));
        if (player == null || connected(player)) return false;
        heroes.remove(key(name));
        room.unreserve(name);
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
        save.seconds = record.seconds();
        save.heroes = heroes.values().stream().map(this::saved).toArray(GameSave.SavedHero[]::new);
        return save;
    }

    private GameSave.SavedHero saved(Player player) {
        var h = new GameSave.SavedHero();
        h.name = player.name;
        h.sheet = player.sheet.toData();
        h.totals = record.totals(player.name);
        h.level = player.level;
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

    private static String key(String name) {
        return name.toLowerCase(Locale.ROOT);
    }
}
