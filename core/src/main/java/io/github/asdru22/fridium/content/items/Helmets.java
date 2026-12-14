package io.github.asdru22.fridium.content.items;

import io.github.asdru22.fridium.content.items.Item.Bonus;
import io.github.asdru22.fridium.items.ItemType;
import io.github.asdru22.fridium.sprites.Sprites;
import io.github.asdru22.fridium.stats.Stat;

/**
 * Items worn on the head.
 */
public final class Helmets {
    public static final Item IRON_HELMET = Item.of("helmet", "Iron Helmet", Sprites.MISSING, ItemType.HELMET,
        Bonus.flat(Stat.DEFENSE, 2),
        Bonus.flat(Stat.MAX_HEALTH, 10));

    private Helmets() {
    }
}
