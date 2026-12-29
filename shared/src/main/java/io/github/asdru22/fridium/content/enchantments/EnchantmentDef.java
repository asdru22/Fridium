package io.github.asdru22.fridium.content.enchantments;

import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.combat.perks.WeaponHits;
import io.github.asdru22.fridium.content.Description;
import io.github.asdru22.fridium.content.DescriptionArgs;
import io.github.asdru22.fridium.content.items.ItemDef.Bonus;
import io.github.asdru22.fridium.items.ItemType;
import io.github.asdru22.fridium.stats.Source;
import io.github.asdru22.fridium.stats.StatNode;

import java.util.List;
import java.util.Set;
import java.util.function.IntFunction;

/**
 * A kind of enchantment an item can be given during play: data only, one constant per id in {@link Enchantments}.
 * While the item is worn, it adds {@link #bonuses} to its wearer's stats and gives them {@link #perks}, both growing
 * with its level. One that gives a fixed amount of health or damage also grows with the level of the item it is on, as
 * the item does ({@link io.github.asdru22.fridium.content.progression.ItemGrowth}): it says so itself. Which
 * enchantments cannot share an item is said in {@link Enchantments#compatible}.
 *
 * @param id          unique key in {@link Enchantments}, the only thing sent over the network
 * @param maxLevel    highest level it can reach, from 1 to {@link #LEVELS}; enchanting higher stops here
 * @param kinds       the kinds of item that can hold it
 * @param basePrice   coins its first level costs, 15 to 30 by how strong it is; {@link #price} gives the others
 * @param bonusesAt   its stat modifiers at a level from 1 to {@code maxLevel}, on an item of some level
 * @param perksAt     its perks at a level from 1 to {@code maxLevel}, on an item of some level
 */
public record EnchantmentDef(String id, int maxLevel, Set<ItemType> kinds, int basePrice,
                             OnItem<List<Bonus>> bonusesAt, OnItem<List<Perk>> perksAt) {
    /**
     * What an enchantment gives at {@code level} on an item of {@code itemLevel}, both from 1.
     */
    @FunctionalInterface
    public interface OnItem<T> {
        T at(int level, int itemLevel);

        /**
         * The same on an item of any level.
         */
        static <T> OnItem<T> any(IntFunction<T> at) {
            return (level, itemLevel) -> at.apply(level);
        }
    }

    /**
     * What each level costs, from the first on, as a multiple of the base price.
     */
    private static final int[] PRICES = {1, 3, 6, 10};
    /**
     * The highest level any enchantment can have.
     */
    public static final int LEVELS = PRICES.length;

    public EnchantmentDef {
        if (maxLevel < 1 || maxLevel > LEVELS)
            throw new IllegalArgumentException(id + ": maxLevel must be from 1 to " + LEVELS);
        if (basePrice <= 0) throw new IllegalArgumentException(id + ": price must be positive");
        kinds = Set.copyOf(kinds);
    }

    /**
     * An enchantment that only changes stats. Registers itself in {@link Enchantments}, so only call it for a constant
     * there.
     */
    static EnchantmentDef ofBonuses(String id, int maxLevel, Set<ItemType> kinds, int basePrice,
                                    IntFunction<List<Bonus>> bonusesAt) {
        return growingBonuses(id, maxLevel, kinds, basePrice, OnItem.any(bonusesAt));
    }

    /**
     * {@link #ofBonuses} for one that also grows with the level of its item.
     */
    static EnchantmentDef growingBonuses(String id, int maxLevel, Set<ItemType> kinds, int basePrice,
                                         OnItem<List<Bonus>> bonusesAt) {
        return Enchantments.REGISTRY.register(
            new EnchantmentDef(id, maxLevel, kinds, basePrice, bonusesAt, OnItem.any(level -> List.of())));
    }

    /**
     * An enchantment that only does things when hits land; registers itself like {@link #ofBonuses}.
     */
    static EnchantmentDef ofPerks(String id, int maxLevel, Set<ItemType> kinds, int basePrice,
                                  IntFunction<List<Perk>> perksAt) {
        return growingPerks(id, maxLevel, kinds, basePrice, OnItem.any(perksAt));
    }

    /**
     * {@link #ofPerks} for one that also grows with the level of its item.
     */
    static EnchantmentDef growingPerks(String id, int maxLevel, Set<ItemType> kinds, int basePrice,
                                       OnItem<List<Perk>> perksAt) {
        return Enchantments.REGISTRY.register(
            new EnchantmentDef(id, maxLevel, kinds, basePrice, OnItem.any(level -> List.of()), perksAt));
    }

    /**
     * {@link #ofPerks} for an enchantment of weapons: whatever its perks do about the hits of whoever holds the weapon,
     * they do for the weapon's own only ({@link WeaponHits}).
     */
    static EnchantmentDef ofWeapon(String id, int maxLevel, Set<ItemType> kinds, int basePrice,
                                   IntFunction<Perk> perkAt) {
        return growingOfWeapon(id, maxLevel, kinds, basePrice, OnItem.any(perkAt));
    }

    /**
     * {@link #ofWeapon} for one that also grows with the level of its weapon.
     */
    static EnchantmentDef growingOfWeapon(String id, int maxLevel, Set<ItemType> kinds, int basePrice,
                                          OnItem<Perk> perkAt) {
        return growingPerks(id, maxLevel, kinds, basePrice,
            (level, itemLevel) -> List.of(new WeaponHits(perkAt.at(level, itemLevel))));
    }

    /**
     * Whether an item of {@code type} can hold it.
     */
    public boolean fits(ItemType type) {
        return kinds.contains(type);
    }

    /**
     * Coins an enchanter asks for it at {@code level}, from 1 to {@link #maxLevel}: all of it, also when it replaces a
     * lower level.
     */
    public int price(int level) {
        return basePrice * PRICES[checked(level) - 1];
    }

    /**
     * Its stat modifiers at {@code level}, from 1 to {@link #maxLevel}, on an item of {@code itemLevel}.
     */
    public List<Bonus> bonuses(int level, int itemLevel) {
        return bonusesAt.at(checked(level), itemLevel);
    }

    /**
     * Its perks at {@code level}, from 1 to {@link #maxLevel}, on an item of {@code itemLevel}.
     */
    public List<Perk> perks(int level, int itemLevel) {
        return perksAt.at(checked(level), itemLevel);
    }

    /**
     * What it does at {@code level} on an item of {@code itemLevel}: the bundle's
     * {@code enchantment.<id>.description}, naming each stat it changes by the stat's name in lower case
     * ({@code {defense}}) and the numbers of its perks.
     */
    public Description description(int level, int itemLevel) {
        var source = new Source.Item(id);
        var stats = StatNode.of(bonuses(level, itemLevel).stream().map(b -> b.build(source)).toArray(StatNode[]::new));
        return Description.of(Description.key("enchantment", id),
            DescriptionArgs.of(stats).and(DescriptionArgs.all(perks(level, itemLevel))));
    }

    private int checked(int level) {
        if (level < 1 || level > maxLevel) throw new IllegalArgumentException(id + ": no level " + level);
        return level;
    }

    /**
     * By id only: the functions it holds compare by identity.
     */
    @Override
    public boolean equals(Object o) {
        return o instanceof EnchantmentDef other && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return id;
    }
}
