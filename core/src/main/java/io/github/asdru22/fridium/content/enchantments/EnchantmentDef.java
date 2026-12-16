package io.github.asdru22.fridium.content.enchantments;

import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.content.Description;
import io.github.asdru22.fridium.content.DescriptionArgs;
import io.github.asdru22.fridium.content.items.ItemDef.Bonus;
import io.github.asdru22.fridium.stats.Source;
import io.github.asdru22.fridium.stats.StatNode;

import java.util.List;
import java.util.function.IntFunction;

/**
 * A kind of enchantment an item can be given during play: data only, one constant per id in {@link Enchantments}.
 * While the item is worn, it adds {@link #bonuses} to its wearer's stats and gives them {@link #perks}, both growing
 * with its level. Which enchantments cannot share an item is said in {@link Enchantments#compatible}.
 *
 * @param id          unique key in {@link Enchantments}, the only thing sent over the network
 * @param maxLevel    highest level it can reach, at least 1; enchanting higher stops here
 * @param bonusesAt   its stat modifiers at a level from 1 to {@code maxLevel}
 * @param perksAt     its perks at a level from 1 to {@code maxLevel}
 */
public record EnchantmentDef(String id, int maxLevel,
                             IntFunction<List<Bonus>> bonusesAt, IntFunction<List<Perk>> perksAt) {
    public EnchantmentDef {
        if (maxLevel < 1) throw new IllegalArgumentException(id + ": maxLevel must be at least 1");
    }

    /**
     * An enchantment that only changes stats. Registers itself in {@link Enchantments}, so only call it for a constant
     * there.
     */
    static EnchantmentDef ofBonuses(String id, int maxLevel,
                                    IntFunction<List<Bonus>> bonusesAt) {
        return Enchantments.REGISTRY.register(
            new EnchantmentDef(id, maxLevel, bonusesAt, level -> List.of()));
    }

    /**
     * An enchantment that only does things when hits land; registers itself like {@link #ofBonuses}.
     */
    static EnchantmentDef ofPerks(String id, int maxLevel,
                                  IntFunction<List<Perk>> perksAt) {
        return Enchantments.REGISTRY.register(
            new EnchantmentDef(id, maxLevel, level -> List.of(), perksAt));
    }

    /**
     * Its stat modifiers at {@code level}, from 1 to {@link #maxLevel}.
     */
    public List<Bonus> bonuses(int level) {
        return bonusesAt.apply(checked(level));
    }

    /**
     * Its perks at {@code level}, from 1 to {@link #maxLevel}.
     */
    public List<Perk> perks(int level) {
        return perksAt.apply(checked(level));
    }

    /**
     * What it does at {@code level}: the bundle's {@code enchantment.<id>.description}, naming each stat it changes by
     * the stat's name in lower case ({@code {defense}}) and the numbers of its perks.
     */
    public Description description(int level) {
        var source = new Source.Item(id);
        var stats = StatNode.of(bonuses(level).stream().map(b -> b.build(source)).toArray(StatNode[]::new));
        return Description.of(Description.key("enchantment", id),
            DescriptionArgs.of(stats).and(DescriptionArgs.all(perks(level))));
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
