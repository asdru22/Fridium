package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.components.inventory.ChestComponent;
import io.github.asdru22.fridium.components.level.PlacedComponent;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.Placed;
import io.github.asdru22.fridium.content.level.TileChange;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

import java.util.Optional;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.function.Function;

/**
 * Server side, one per {@link Match}: ties what the match spawns from its map's markers and props to the map's
 * {@link LevelState}. Says what is gone for good, marks what is spawned with what it is on the map
 * ({@link PlacedComponent}), records kills, pickups and opened chests, keeps what lives and lies in the room
 * ({@link RoomContents}), and gives the rolls that must come out the
 * same on every visit: which mob a marker spawns, and each player's loot from a chest. Tick thread only.
 */
final class LevelRecorder {
    private final LevelState state;
    /**
     * For loot of a chest and stock of a merchant that is not of the map, which need not roll the same again.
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
     * Whether what {@code thing} spawns is gone for good: a mob killed or an item taken.
     */
    boolean gone(Placed thing) {
        return state.used(thing);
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
     * Random numbers for which mob {@code thing} spawns: the same mob on every visit.
     */
    SplittableRandom mobRoll(Placed thing) {
        return state.rng(thing, "mob");
    }

    /**
     * Keeps {@code thing} on {@code e}, which it spawned, so what happens to {@code e} is recorded for it.
     */
    Entity mark(Placed thing, Entity e) {
        return e.addComponent(PlacedComponent.class, new PlacedComponent(thing));
    }

    /**
     * The mob of {@code thing} is dying. Told every tick until it is gone; only the first time changes anything. Not
     * saved at once: a game killed before the next save gets the mob back, but also loses what its kill gave.
     */
    void killed(Placed thing) {
        state.use(thing);
    }

    /**
     * {@code drop} was picked up; if it is of the map, it stays taken.
     */
    void taken(Entity drop) {
        placed(drop).ifPresent(state::use);
    }

    /**
     * The player with id {@code uid} opened {@code chest}; if it is of the map, it stays open for that player.
     */
    void opened(Entity chest, String uid) {
        placed(chest).ifPresent(thing -> {
            state.open(thing, uid);
            changed = true;
        });
    }

    /**
     * Ids of the players whose heroes the campfire of {@code thing} healed.
     */
    Set<String> warmedAt(Placed thing) {
        return state.warmed(thing);
    }

    /**
     * {@code fire} healed the hero of the player with id {@code uid}; if it is of the map, it stays out for that
     * player, saved at once.
     */
    void warmed(Entity fire, String uid) {
        placed(fire).ifPresent(thing -> {
            state.warm(thing, uid);
            changed = true;
        });
    }

    /**
     * Marks every chest of {@code world} the player with id {@code uid} opened before as opened for its new
     * {@code connection}.
     */
    void reopen(World world, int connection, String uid) {
        world.each(ChestComponent.class, PlacedComponent.class, (chest, from) -> {
            if (state.opened(from.as(), uid)) chest.openedBy.add(connection);
        });
    }

    /**
     * Random numbers for {@code chest}'s loot for the player with id {@code uid}: for a chest of the map, the same
     * every time for that player.
     */
    SplittableRandom chestRolls(Entity chest, String uid) {
        return placed(chest).map(thing -> state.rng(thing, "loot " + uid)).orElse(rng);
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
     * its own, and kept from then on. One not of the map, as a summoned one, is lost on a reload, so its
     * stock is rolled on every call and not kept.
     */
    Stock stock(Entity merchant, Function<SplittableRandom, Stock> roll) {
        return placed(merchant).map(thing -> state.stock(thing).orElseGet(() -> {
            var stock = roll.apply(state.rng(thing, "stock"));
            state.stock(thing, stock);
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

    private static Optional<Placed> placed(Entity e) {
        return e.getComponent(PlacedComponent.class).map(PlacedComponent::as);
    }
}
