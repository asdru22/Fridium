package io.github.asdru22.fridium.content.items;

import io.github.asdru22.fridium.content.items.Item.Bonus;
import io.github.asdru22.fridium.items.ItemType;
import io.github.asdru22.fridium.sprites.Sprites;
import io.github.asdru22.fridium.stats.Stat;

/**
 * Items worn on the chest.
 */
public final class Chestplates {
    public static final Item IRON_CHESTPLATE = Item.of("chestplate", "Iron Chestplate", Sprites.MISSING,
        ItemType.CHESTPLATE,
        Bonus.flat(Stat.DEFENSE, 4),
        Bonus.flat(Stat.MAX_HEALTH, 25));

    private Chestplates() {
    }
}
