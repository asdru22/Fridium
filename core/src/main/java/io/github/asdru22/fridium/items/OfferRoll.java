package io.github.asdru22.fridium.items;

import io.github.asdru22.fridium.content.enchantments.EnchantmentDef;
import io.github.asdru22.fridium.content.enchantments.Enchantments;

import java.util.ArrayList;
import java.util.SplittableRandom;

/**
 * What an enchanter offers for an item: {@link #SHOWN} different enchantments picked evenly among those that would make
 * it better, each at a random level above the one it has, high ones rarer. Fewer once fewer are left.
 */
final class OfferRoll {
    static final int SHOWN = 3;
    /**
     * How often each level comes up, from the first on, against the others an offer could have.
     */
    private static final int[] WEIGHTS = {60, 25, 11, 4};

    private OfferRoll() {
    }

    /**
     * The offers for {@code item} as it is, enchantments included: the same for the same {@code seed}.
     */
    static Offers of(ItemInstance item, long seed) {
        var rng = new SplittableRandom(seed);
        var left = new ArrayList<EnchantmentDef>();
        for (var def : Enchantments.all())
            if (item.canEnchant(def) && item.level(def) < def.maxLevel()) left.add(def);
        var list = new ArrayList<Enchant>();
        while (list.size() < SHOWN && !left.isEmpty()) {
            var def = left.remove(rng.nextInt(left.size()));
            list.add(new Enchant(def, level(rng, item.level(def) + 1, def.maxLevel())));
        }
        return Offers.of(list, rng.nextLong());
    }

    /**
     * A random level from {@code from} to {@code to}, by {@link #WEIGHTS}.
     */
    private static int level(SplittableRandom rng, int from, int to) {
        int total = 0;
        for (int level = from; level <= to; level++) total += WEIGHTS[level - 1];
        int roll = rng.nextInt(total);
        int level = from;
        while ((roll -= WEIGHTS[level - 1]) >= 0) level++;
        return level;
    }
}
