package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.components.inventory.ChestComponent;
import io.github.asdru22.fridium.components.level.SpawnMarkerComponent;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.Marker;
import io.github.asdru22.fridium.content.level.TileChange;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

import java.util.Optional;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.function.Function;

/**
 * Server side, one per {@link Match}: ties what the match spawns from its map's markers to the map's
 * {@link LevelState}. Says what is gone for good, marks what is spawned with its marker
 * ({@link SpawnMarkerComponent}), records kills, pickups and opened chests, keeps what lives and lies in the room
 * ({@link RoomContents}), and gives the rolls that must come out the
 * same on every visit: which mob a marker spawns, and each player's loot from a chest. Tick thread only.
 */
final class LevelRecorder {
    private final LevelState state;
    /**
     * For loot of a chest and stock of a merchant that came from no marker, which need not roll the same again.
     */
    private final SplittableRandom rng;
    /**
     * Whether a tile of the level changed, a chest was opened, enchantment offers rolled or bought, an item raised, skills
     * reset, or a merchant's stock rolled or bought from, since {@link #takeChanged} last asked.
     */
    private boolean changed;

    LevelRecorder(LevelState state, SplittableRandom rng) {
        this.state = state;
        this.rng = rng;
    }

    /**
     * Makes the tiles of {@code level}, just built, what they became before.
     */
    void applyChanges(Level level) {
        state.applyChanges(level);
    }

    /**
     * A tile of the level changed for good, saved at once with the fight that did it: closing the game must not bring a
     * boss's pillar and health back.
     */
    void changed(TileChange change) {
        state.change(change);
        changed = true;
    }

    /**
     * Whether what {@code marker} spawns is gone for good: a mob killed or an item taken.
     */
    boolean gone(Marker marker) {
        return state.used(marker);
    }

    /**
     * What lived and lay in the room when it was last kept: spawned in place of what the markers say. Empty for a room
     * never kept.
     */
    Optional<RoomContents> contents() {
        return state.contents();
    }

    /**
     * Keeps what lives and lies in {@code world} now in the room's state, for the save and for a match built from it.
     */
    void keep(World world) {
        state.keep(RoomContents.of(world));
    }

    /**
     * Random numbers for which mob {@code marker} spawns: the same mob on every visit.
     */
    SplittableRandom mobRoll(Marker marker) {
        return state.rng(marker, "mob");
    }

    /**
     * Keeps {@code marker} on {@code e}, which it spawned, so what happens to {@code e} is recorded for it.
     */
    Entity mark(Marker marker, Entity e) {
        return e.addComponent(SpawnMarkerComponent.class, new SpawnMarkerComponent(marker));
    }

    /**
     * The mob of {@code marker} is dying. Told every tick until it is gone; only the first time changes anything. Not
     * saved at once: a game killed before the next save gets the mob back, but also loses what its kill gave.
     */
    void killed(Marker marker) {
        state.use(marker);
    }

    /**
     * {@code drop} was picked up; if it came from a marker, it stays taken.
     */
    void taken(Entity drop) {
        marker(drop).ifPresent(state::use);
    }

    /**
     * The player with id {@code uid} opened {@code chest}; if it came from a marker, it stays open for that player.
     */
    void opened(Entity chest, String uid) {
        marker(chest).ifPresent(marker -> {
            state.open(marker, uid);
            changed = true;
        });
    }

    /**
     * Ids of the players whose heroes the campfire of {@code marker} healed.
     */
    Set<String> warmedAt(Marker marker) {
        return state.warmed(marker);
    }

    /**
     * {@code fire} healed the hero of the player with id {@code uid}; if it came from a marker, it stays out for that
     * player, saved at once.
     */
    void warmed(Entity fire, String uid) {
        marker(fire).ifPresent(marker -> {
            state.warm(marker, uid);
            changed = true;
        });
    }

    /**
     * Marks every chest of {@code world} the player with id {@code uid} opened before as opened for its new
     * {@code connection}.
     */
    void reopen(World world, int connection, String uid) {
        world.each(ChestComponent.class, SpawnMarkerComponent.class, (chest, from) -> {
            if (state.opened(from.marker(), uid)) chest.openedBy.add(connection);
        });
    }

    /**
     * Random numbers for {@code chest}'s loot for the player with id {@code uid}: for a chest of the map, the same
     * every time for that player.
     */
    SplittableRandom chestRolls(Entity chest, String uid) {
        return marker(chest).map(marker -> state.rng(marker, "loot " + uid)).orElse(rng);
    }

    /**
     * The seed of an item's first enchantment offers ({@link LevelState#offerSeed}).
     */
    long offerSeed(String uid, ItemDef item, int twins) {
        return state.offerSeed(uid, item, twins);
    }

    /**
     * A player's items got their first offers.
     */
    void offersRolled() {
        state.offersRolled();
        changed = true;
    }

    /**
     * A player bought an offer.
     */
    void offerBought() {
        changed = true;
    }

    /**
     * A player had an item raised.
     */
    void itemRaised() {
        changed = true;
    }

    /**
     * A player had its skills reset.
     */
    void skillsReset() {
        changed = true;
    }

    /**
     * What {@code merchant} sells: for one of the map, rolled by {@code roll} the first time, with random numbers of
     * its own, and kept from then on. One that came from no marker, as a summoned one, is lost on a reload, so its
     * stock is rolled on every call and not kept.
     */
    Stock stock(Entity merchant, Function<SplittableRandom, Stock> roll) {
        return marker(merchant).map(marker -> state.stock(marker).orElseGet(() -> {
            var stock = roll.apply(state.rng(marker, "stock"));
            state.stock(marker, stock);
            changed = true;
            return stock;
        })).orElseGet(() -> roll.apply(rng));
    }

    /**
     * A player bought from a merchant's stock.
     */
    void stockSold() {
        changed = true;
    }

    /**
     * Whether a tile changed, a chest was opened, enchantment offers rolled or bought, an item raised, skills reset, or a merchant's stock
     * rolled or bought from, since the last call, so the game is saved now: closing the game must never let a chest be opened twice, nor undo a purchase. Forgets it.
     */
    boolean takeChanged() {
        boolean taken = changed;
        changed = false;
        return taken;
    }

    private static Optional<Marker> marker(Entity e) {
        return e.getComponent(SpawnMarkerComponent.class).map(SpawnMarkerComponent::marker);
    }
}
