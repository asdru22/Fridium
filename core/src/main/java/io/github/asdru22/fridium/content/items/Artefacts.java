package io.github.asdru22.fridium.content.items;

import io.github.asdru22.fridium.content.items.ItemDef.Bonus;
import io.github.asdru22.fridium.items.ItemType;
import io.github.asdru22.fridium.items.Rarity;
import io.github.asdru22.fridium.sprites.Sprites;
import io.github.asdru22.fridium.stats.Stat;

/**
 * Items worn around the neck.
 */
public final class Artefacts {
    public static final ItemDef AMULET = ItemDef.of("amulet", "Amulet", Sprites.MISSING_ITEM, ItemType.ARTEFACT, Rarity.LEGENDARY, 2,
        Bonus.flat(Stat.MAX_HEALTH, 30),
        Bonus.percent(Stat.DAMAGE, 40));

    private Artefacts() {
    }
}
