package io.github.asdru22.fridium.content.items;

import io.github.asdru22.fridium.content.items.ItemDef.Bonus;
import io.github.asdru22.fridium.content.sets.ArmorSets;
import io.github.asdru22.fridium.items.ItemType;
import io.github.asdru22.fridium.items.Rarity;
import io.github.asdru22.fridium.sprites.Sprites;
import io.github.asdru22.fridium.stats.Stat;

/**
 * Items worn on the chest.
 */
public final class Chestplates {
    public static final ItemDef IRON_CHESTPLATE = ItemDef.of("chestplate", "Iron Chestplate", Sprites.MISSING_ITEM,
        ItemType.CHESTPLATE, Rarity.EPIC, 1, ArmorSets.IRON,
        Bonus.flat(Stat.DEFENSE, 4),
        Bonus.flat(Stat.MAX_HEALTH, 25));

    private Chestplates() {
    }
}
