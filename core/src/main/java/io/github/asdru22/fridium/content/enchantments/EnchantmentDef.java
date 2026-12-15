package io.github.asdru22.fridium.content.enchantments;

/**
 * A kind of enchantment an item can be given during play: data only, one constant per id in {@link Enchantments}.
 * What it does at each level is added with the loadout; until then it only names itself.
 *
 * @param id       unique key in {@link Enchantments}, the only thing sent over the network
 * @param name     shown in the tooltip, followed by the level in roman numerals
 * @param maxLevel highest level it can reach, at least 1; enchanting higher stops here
 */
public record EnchantmentDef(String id, String name, int maxLevel) {
    public EnchantmentDef {
        if (maxLevel < 1) throw new IllegalArgumentException(id + ": maxLevel must be at least 1");
    }
}
