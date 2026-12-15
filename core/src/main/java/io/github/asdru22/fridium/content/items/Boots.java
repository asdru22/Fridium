package io.github.asdru22.fridium.content.items;

import io.github.asdru22.fridium.content.items.ItemDef.Bonus;
import io.github.asdru22.fridium.content.sets.ArmorSets;
import io.github.asdru22.fridium.items.ItemType;
import io.github.asdru22.fridium.items.Rarity;
import io.github.asdru22.fridium.sprites.Sprites;
import io.github.asdru22.fridium.stats.Stat;

/**
 * Items worn on the feet.
 */
public final class Boots {
    public static final ItemDef LEATHER_BOOTS = ItemDef.of("boots", "Leather Boots", Sprites.MISSING, ItemType.BOOTS, Rarity.COMMON,
        Bonus.flat(Stat.DEFENSE, 1),
        Bonus.flat(Stat.DODGE_CHANCE, 0.95));
    public static final ItemDef IRON_BOOTS = ItemDef.of("iron_boots", "Iron Boots", Sprites.MISSING, ItemType.BOOTS,
        Rarity.RARE, ArmorSets.IRON,
        Bonus.flat(Stat.DEFENSE, 2));

    private Boots() {
    }
}
