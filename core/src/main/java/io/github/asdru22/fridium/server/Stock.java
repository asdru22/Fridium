package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.content.items.Items;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.server.save.GameSave;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.SplittableRandom;
import java.util.function.Predicate;

/**
 * What one merchant sells, to the whole party: each entry one item, gone for everyone once anyone buys it and never
 * refilled. An entry keeps its index for good, sold or not, so a click on one never means its neighbour. Kept in its
 * room's {@link LevelState}.
 */
final class Stock {
    /**
     * How many times the coins an item sells for it costs.
     */
    static final double MARKUP = 2.4;
    /**
     * Items for each player of the party, and what comes on top.
     */
    static final int PER_PLAYER = 2, EXTRA = 1;

    private final List<ItemDef> items;
    private final boolean[] sold;

    private Stock(List<ItemDef> items, boolean[] sold) {
        this.items = List.copyOf(items);
        this.sold = sold;
    }

    /**
     * A stock for a party of {@code players} with heroes of the classes {@code heroes}, out of {@code pool}: first an
     * item for each class, one its heroes can use, then any others, no item twice as long as the pool lasts.
     *
     * @throws IllegalArgumentException if {@code pool} is empty
     */
    static Stock roll(Collection<ItemDef> pool, EnumSet<HeroClass> heroes, int players, SplittableRandom rng) {
        if (pool.isEmpty()) throw new IllegalArgumentException("Nothing to sell");
        var items = new ArrayList<ItemDef>();
        for (var hero : heroes) {
            var def = Heroes.of(hero);
            draw(pool, items, item -> def.canUse(item.type()), rng);
        }
        while (items.size() < PER_PLAYER * players + EXTRA) draw(pool, items, item -> true, rng);
        return new Stock(items, new boolean[items.size()]);
    }

    /**
     * Adds to {@code drawn} one item of {@code pool} that {@code fits}, one not drawn yet if there is any; none if
     * nothing fits.
     */
    private static void draw(Collection<ItemDef> pool, List<ItemDef> drawn, Predicate<ItemDef> fits,
                             SplittableRandom rng) {
        var fitting = pool.stream().filter(fits).toList();
        var fresh = fitting.stream().filter(item -> !drawn.contains(item)).toList();
        var from = fresh.isEmpty() ? fitting : fresh;
        if (!from.isEmpty()) drawn.add(from.get(rng.nextInt(from.size())));
    }

    /**
     * @throws IllegalArgumentException if {@code saved} names an item that does not exist, or is cut short
     */
    static Stock restore(GameSave.SavedStock saved) {
        if (saved.items.length != saved.sold.length) throw new IllegalArgumentException("A stock cut short");
        var items = new ArrayList<ItemDef>();
        for (var id : saved.items) items.add(Items.get(id));
        return new Stock(items, saved.sold.clone());
    }

    /**
     * This stock as a save keeps it, of the merchant whose marker is on tile (f, g).
     */
    GameSave.SavedStock toSave(int f, int g) {
        var saved = new GameSave.SavedStock();
        saved.f = f;
        saved.g = g;
        saved.items = items.stream().map(ItemDef::id).toArray(String[]::new);
        saved.sold = sold.clone();
        return saved;
    }

    /**
     * How many entries it has, sold ones included.
     */
    int size() {
        return items.size();
    }

    boolean has(int entry) {
        return entry >= 0 && entry < items.size();
    }

    /**
     * What entry {@code entry} holds, or held before it was sold.
     */
    ItemDef item(int entry) {
        return items.get(entry);
    }

    boolean sold(int entry) {
        return sold[entry];
    }

    /**
     * Coins entry {@code entry} costs.
     */
    int price(int entry) {
        return (int) Math.round(MARKUP * item(entry).value());
    }

    /**
     * {@code buyer} buys entry {@code entry}: item and coins change hands, or nothing changes at all.
     */
    TradeAnswer buy(int entry, HeroSheet buyer) {
        if (sold[entry]) return TradeAnswer.SOLD;
        var answer = buyer.buy(item(entry), price(entry));
        if (answer == TradeAnswer.BOUGHT) sold[entry] = true;
        return answer;
    }
}
