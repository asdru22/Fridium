package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.level.Marker;
import io.github.asdru22.fridium.random.Seeds;
import io.github.asdru22.fridium.server.route.RoomId;
import io.github.asdru22.fridium.server.save.GameSave;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.SplittableRandom;

/**
 * One room's whole state: what the party did for good on its map (mobs killed, items taken, chests opened, and by
 * whom), and, once the room was {@link #keep kept}, what lived and lay in it ({@link RoomContents}). It outlives each
 * {@link Match} on the map and goes into the save, so a cleared level stays cleared and a reload finds every room as
 * the party left it. What the map placed is kept by marker tile: the map says the rest, a tile has one marker at most,
 * and a tile still names the same thing after other markers were added to the map. While the party plays the room's
 * depth its {@link Match} is kept ({@link Matches}) and is the room; this catches up with it before each save.
 */
final class LevelState {
    private final long seed;
    /**
     * Whether every marker counts as used, so nothing of the map spawns.
     */
    private final boolean spent;
    /**
     * Tiles whose mob was killed or whose item was taken.
     */
    private final Set<Tile> used = new LinkedHashSet<>();
    /**
     * Ids of the players who opened the chest on each tile. Not connections or names: a player who comes back
     * has a new connection, and may have a new name.
     */
    private final Map<Tile, Set<String>> opened = new LinkedHashMap<>();
    /**
     * Times enchantment offers were rolled here, so that no two rolls come out alike.
     */
    private int offerRolls;
    /**
     * What the merchant on each tile sells, once the party reached the room: what was bought stays bought, however many
     * players come back.
     */
    private final Map<Tile, Stock> stocks = new LinkedHashMap<>();
    /**
     * What lived and lay in the room when it was last kept, or null for one never kept: its markers then say what is
     * in it.
     */
    private RoomContents contents;
    /**
     * What built the room's level ({@link io.github.asdru22.fridium.server.route.BuiltRoom#pin}), or null for one not
     * built yet. Marker tiles name the same things only on the same level.
     */
    private String pin;

    /**
     * An untouched level, whose rolls follow from {@code seed}.
     */
    LevelState(long seed) {
        this(seed, false);
    }

    private LevelState(long seed, boolean spent) {
        this.seed = seed;
        this.spent = spent;
    }

    /**
     * A level where no mob or item of its map appears, never saved: the lobby once the run began, so a player who comes
     * back finds no training dummy.
     */
    static LevelState spent(long seed) {
        return new LevelState(seed, true);
    }

    /**
     * The room {@code saved} kept, with the {@code seed} it had.
     *
     * @throws IllegalArgumentException if it names an item that does not exist
     */
    static LevelState restore(long seed, GameSave.SavedRoom saved) {
        var state = new LevelState(seed);
        for (var at : saved.used) state.used.add(new Tile(at.f, at.g));
        for (var chest : saved.chests)
            for (var uid : chest.openedBy) state.open(new Tile(chest.f, chest.g), uid);
        if (saved.contents != null) state.contents = RoomContents.restore(saved.contents);
        state.pin = saved.source;
        state.offerRolls = saved.offerRolls;
        for (var stock : saved.stocks) state.stocks.put(new Tile(stock.f, stock.g), Stock.restore(stock));
        return state;
    }

    /**
     * Random numbers for the roll called {@code roll} of {@code marker}, such as which mob it spawns: the same each
     * time, so a mob that was not killed is the same mob when the party comes back. Each roll has its own, so one says
     * nothing of another.
     */
    SplittableRandom rng(Marker marker, String roll) {
        return new SplittableRandom(Seeds.of(Seeds.of(seed, marker.f(), marker.g()), roll));
    }

    /**
     * The seed of the first offers of the item with id {@code item} that the player with id {@code uid} shows an
     * enchanter here now, {@code twins} others of the same item shown with it getting theirs first. The same until
     * {@link #offersRolled}, so loading the game from before the visit gives the same offers.
     */
    long offerSeed(String uid, String item, int twins) {
        return Seeds.of(Seeds.of(Seeds.of(seed, "offers", offerRolls), uid), item, twins);
    }

    /**
     * Offers were rolled from {@link #offerSeed}: the next ones come from other seeds.
     */
    void offersRolled() {
        offerRolls++;
    }

    /**
     * The mob or item of {@code marker} is gone for good. Doing it again changes nothing.
     */
    void use(Marker marker) {
        used.add(Tile.of(marker));
    }

    boolean used(Marker marker) {
        return spent || used.contains(Tile.of(marker));
    }

    /**
     * The player with id {@code uid} opened the chest of {@code marker}.
     */
    void open(Marker marker, String uid) {
        open(Tile.of(marker), uid);
    }

    private void open(Tile tile, String uid) {
        opened.computeIfAbsent(tile, t -> new LinkedHashSet<>()).add(uid);
    }

    boolean opened(Marker marker, String uid) {
        return opened.getOrDefault(Tile.of(marker), Set.of()).contains(uid);
    }

    /**
     * What the merchant of {@code marker} sells, or empty before its first {@link #stock(Marker, Stock) stock}.
     */
    Optional<Stock> stock(Marker marker) {
        return Optional.ofNullable(stocks.get(Tile.of(marker)));
    }

    /**
     * The merchant of {@code marker} sells {@code stock} from now on.
     */
    void stock(Marker marker, Stock stock) {
        stocks.put(Tile.of(marker), stock);
    }

    /**
     * What lives and lies in the room now is {@code contents}: a match built from this spawns that in place of the
     * mobs and items of its markers.
     */
    void keep(RoomContents contents) {
        this.contents = contents;
    }

    /**
     * What lived and lay in the room when it was last {@link #keep kept}; empty for a room never kept.
     */
    Optional<RoomContents> contents() {
        return spent ? Optional.empty() : Optional.ofNullable(contents);
    }

    /**
     * What built the room's level, or null for one not built yet.
     */
    String pin() {
        return pin;
    }

    /**
     * The room's level was built as {@code pin} says.
     */
    void pin(String pin) {
        this.pin = pin;
    }

    /**
     * Room {@code room} as a save keeps it.
     */
    GameSave.SavedRoom toSave(RoomId room) {
        var saved = new GameSave.SavedRoom();
        saved.room = room.toSave();
        saved.used = used.stream().map(Tile::toSave).toArray(GameSave.SavedTile[]::new);
        saved.chests = opened.entrySet().stream().map(entry -> {
            var chest = new GameSave.SavedChest();
            chest.f = entry.getKey().f;
            chest.g = entry.getKey().g;
            chest.openedBy = entry.getValue().toArray(String[]::new);
            return chest;
        }).toArray(GameSave.SavedChest[]::new);
        saved.contents = contents == null ? null : contents.toSave();
        saved.source = pin;
        saved.offerRolls = offerRolls;
        saved.stocks = stocks.entrySet().stream()
            .map(entry -> entry.getValue().toSave(entry.getKey().f, entry.getKey().g))
            .toArray(GameSave.SavedStock[]::new);
        return saved;
    }

    /**
     * The tile of a marker, which names it on its map.
     */
    record Tile(int f, int g) {
        static Tile of(Marker marker) {
            return new Tile(marker.f(), marker.g());
        }

        GameSave.SavedTile toSave() {
            var at = new GameSave.SavedTile();
            at.f = f;
            at.g = g;
            return at;
        }
    }
}
