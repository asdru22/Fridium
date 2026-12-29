package io.github.asdru22.fridium.content.loot;

import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.content.items.Items;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.ItemType;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.SplittableRandom;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * A kind of item to be found: every one in the game, the same at every depth, so a new item needs no table. Of what a
 * player finds, {@link #SUITED} suits its hero ({@link ItemDef#suits}) and the rest suits others, however many items
 * there are of either: that is rolled first, then the rarity, then the item. What suits everyone, as artefacts do, has
 * no other side.
 */
public enum LootPool {
    WEAPONS(type -> type.fits(EquipSlot.WEAPON)),
    ARTEFACTS(type -> type == ItemType.ARTEFACT),
    ARMOR(type -> !WEAPONS.holds.test(type) && !ARTEFACTS.holds.test(type));

    /**
     * Share of what a player finds that suits its hero, as long as there is something on both sides.
     */
    public static final double SUITED = 0.6;

    private final Predicate<ItemType> holds;

    LootPool(Predicate<ItemType> holds) {
        this.holds = holds;
    }

    /**
     * Every item of the pool, in a fixed order. Asked for at each roll rather than kept: this class may load while the
     * {@link Items} are still being made.
     */
    public List<ItemDef> items() {
        return Items.all().stream().filter(item -> holds.test(item.type())).toList();
    }

    /**
     * One item for {@code finder}, or empty if none of the pool is found there.
     */
    public Optional<ItemDef> roll(RarityOdds odds, Finder finder, SplittableRandom rng) {
        return roll(items(), odds, finder, rng);
    }

    /**
     * {@link #roll(RarityOdds, Finder, SplittableRandom)} out of {@code items}. With nothing to be found on one side, the
     * other gives everything.
     */
    static Optional<ItemDef> roll(Collection<ItemDef> items, RarityOdds odds, Finder finder, SplittableRandom rng) {
        var sides = items.stream().filter(item -> odds.gives(item.rarity(), finder.place()))
            .collect(Collectors.partitioningBy(item -> item.suits(finder.hero())));
        boolean suited = rng.nextDouble() < SUITED;
        var side = sides.get(suited).isEmpty() ? sides.get(!suited) : sides.get(suited);
        return odds.pick(side, finder.place(), finder.luck(), rng);
    }
}
