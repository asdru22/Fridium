package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.level.Marker;
import io.github.asdru22.fridium.random.Seeds;
import io.github.asdru22.fridium.server.route.RoomId;
import io.github.asdru22.fridium.server.save.GameSave;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;

/**
 * What the party did for good on one map: mobs killed, items taken, chests opened, and by whom. It outlives each
 * {@link Match} on the map and goes into the save, so a cleared level stays cleared. Only what differs from the map is
 * kept, by marker tile: the map says the rest, a tile has one marker at most, and a tile still names the same thing
 * after other markers were added to the map. While the party plays the room's depth its {@link Match} is kept
 * ({@link Matches}), so the rest stays too; only a match built anew from this, after a reload, brings living mobs back
 * unhurt on their marker and loses loot left on the floor.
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
     */
    static LevelState restore(long seed, GameSave.SavedRoom saved) {
        var state = new LevelState(seed);
        for (var at : saved.used) state.used.add(new Tile(at.f, at.g));
        for (var chest : saved.chests)
            for (var uid : chest.openedBy) state.open(new Tile(chest.f, chest.g), uid);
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
     * Room {@code room} as a save keeps it.
     */
    GameSave.SavedRoom toSave(RoomId room) {
        var saved = new GameSave.SavedRoom();
        saved.room = room.toSave();
        saved.used = used.stream().map(tile -> {
            var at = new GameSave.SavedTile();
            at.f = tile.f;
            at.g = tile.g;
            return at;
        }).toArray(GameSave.SavedTile[]::new);
        saved.chests = opened.entrySet().stream().map(entry -> {
            var chest = new GameSave.SavedChest();
            chest.f = entry.getKey().f;
            chest.g = entry.getKey().g;
            chest.openedBy = entry.getValue().toArray(String[]::new);
            return chest;
        }).toArray(GameSave.SavedChest[]::new);
        return saved;
    }

    private record Tile(int f, int g) {
        static Tile of(Marker marker) {
            return new Tile(marker.f(), marker.g());
        }
    }
}
