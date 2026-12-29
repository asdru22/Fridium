package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.content.loot.LootPlace;
import io.github.asdru22.fridium.content.loot.RarityOdds;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.server.save.GameSave;
import io.github.asdru22.fridium.server.save.SavedItem;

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

    private static final RarityOdds ODDS = RarityOdds.ORDINARY;

    private final List<ItemInstance> items;
    private final boolean[] sold;

    private Stock(List<ItemInstance> items, boolean[] sold) {
        this.items = List.copyOf(items);
        this.sold = sold;
    }

    /**
     * A stock for a party of {@code players} with heroes of the classes {@code heroes}, out of {@code pool} as found at
     * {@code place}: first an item for each class, one that suits it, then any others, no item twice as long as the pool
     * lasts. As rare as what a chest there gives.
     *
     * @throws IllegalArgumentException if nothing of {@code pool} is found there
     */
    static Stock roll(Collection<ItemDef> pool, LootPlace place, EnumSet<HeroClass> heroes, int players,
                      SplittableRandom rng) {
        var goods = pool.stream().filter(item -> ODDS.gives(item.rarity(), place)).toList();
        if (goods.isEmpty()) throw new IllegalArgumentException("Nothing to sell");
        var items = new ArrayList<ItemDef>();
        for (var hero : heroes) {
            var def = Heroes.of(hero);
            draw(goods, place, items, item -> item.suits(def), rng);
        }
        while (items.size() < PER_PLAYER * players + EXTRA) draw(goods, place, items, item -> true, rng);
        return new Stock(items.stream().map(item -> ItemInstance.plain(item, place.level())).toList(),
            new boolean[items.size()]);
    }

    /**
     * Adds to {@code drawn} one item of {@code goods} that {@code fits}, one not drawn yet if there is any; none if
     * nothing fits.
     */
    private static void draw(Collection<ItemDef> goods, LootPlace place, List<ItemDef> drawn, Predicate<ItemDef> fits,
                             SplittableRandom rng) {
        var fitting = goods.stream().filter(fits).toList();
        var fresh = fitting.stream().filter(item -> !drawn.contains(item)).toList();
        ODDS.pick(fresh.isEmpty() ? fitting : fresh, place, 0, rng).ifPresent(drawn::add);
    }

    /**
     * @throws IllegalArgumentException if {@code saved} names an item that does not exist or has a level below 1, or is cut short
     */
    static Stock restore(GameSave.SavedStock saved) {
        if (saved.items.length != saved.sold.length) throw new IllegalArgumentException("A stock cut short");
        var items = new ArrayList<ItemInstance>();
        for (var item : saved.items) items.add(item.toItem());
        return new Stock(items, saved.sold.clone());
    }

    /**
     * This stock as a save keeps it, of the merchant whose marker is on tile (f, g).
     */
    GameSave.SavedStock toSave(int f, int g) {
        var saved = new GameSave.SavedStock();
        saved.f = f;
        saved.g = g;
        saved.items = items.stream().map(item -> SavedItem.of(item, null)).toArray(SavedItem[]::new);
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
    ItemInstance item(int entry) {
        return items.get(entry);
    }

    boolean sold(int entry) {
        return sold[entry];
    }

    /**
     * Coins entry {@code entry} costs.
     */
    int price(int entry) {
        return (int) Math.round(MARKUP * item(entry).def().value());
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
