package io.github.asdru22.fridium.items;

import io.github.asdru22.fridium.content.enchantments.EnchantmentDef;

/**
 * One enchantment on one item, at a level from 1 to its {@link EnchantmentDef#maxLevel}.
 */
public record Enchant(EnchantmentDef def, int level) {
    public Enchant {
        if (def == null) throw new IllegalArgumentException("No enchantment");
        if (level < 1) throw new IllegalArgumentException(def.id() + ": level must be at least 1");
    }

    /**
     * Coins an enchanter asks for it ({@link EnchantmentDef#price}).
     */
    public int price() {
        return def.price(level);
    }
}
