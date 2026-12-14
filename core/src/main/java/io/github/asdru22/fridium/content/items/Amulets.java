package io.github.asdru22.fridium.content.items;

import io.github.asdru22.fridium.content.items.ItemDef.Bonus;
import io.github.asdru22.fridium.items.ItemType;
import io.github.asdru22.fridium.sprites.Sprites;
import io.github.asdru22.fridium.stats.Stat;

/**
 * Items worn around the neck.
 */
public final class Amulets {
    public static final ItemDef AMULET = ItemDef.of("amulet", "Amulet", Sprites.MISSING, ItemType.AMULET,
        Bonus.flat(Stat.MAX_HEALTH, 30),
        Bonus.percent(Stat.DAMAGE, 40));

    private Amulets() {
    }
}
