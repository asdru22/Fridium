package io.github.asdru22.fridium.content.items;

import io.github.asdru22.fridium.content.items.ItemDef.Bonus;
import io.github.asdru22.fridium.content.sets.ArmorSets;
import io.github.asdru22.fridium.items.ItemType;
import io.github.asdru22.fridium.items.Rarity;
import io.github.asdru22.fridium.sprites.Sprites;
import io.github.asdru22.fridium.stats.Stat;

/**
 * Items worn on the head.
 */
public final class Helmets {
    public static final ItemDef IRON_HELMET = ItemDef.of("helmet", "Iron Helmet", Sprites.MISSING_ITEM, ItemType.HELMET, Rarity.RARE, 1, ArmorSets.IRON,
        Bonus.flat(Stat.DEFENSE, 2),
        Bonus.flat(Stat.MAX_HEALTH, 10));

    private Helmets() {
    }
}
