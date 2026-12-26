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
    public static final ItemDef LEATHER_BOOTS = ItemDef.builder("boots")
        .sprite(Sprites.MISSING_ITEM)
        .type(ItemType.BOOTS)
        .rarity(Rarity.COMMON)
        .bonuses(Bonus.flat(Stat.DEFENSE, 1))
        .register();
    public static final ItemDef IRON_BOOTS = ItemDef.builder("iron_boots")
        .sprite(Sprites.MISSING_ITEM)
        .type(ItemType.BOOTS)
        .rarity(Rarity.RARE)
        .level(1)
        .set(ArmorSets.IRON)
        .bonuses(Bonus.flat(Stat.DEFENSE, 2))
        .register();

    /**
     * The second tier's boots: a little quicker too.
     */
    public static final ItemDef CHAIN_BOOTS = ItemDef.builder("chain_boots")
        .sprite(Sprites.MISSING_ITEM)
        .type(ItemType.BOOTS)
        .rarity(Rarity.RARE)
        .level(3)
        .set(ArmorSets.CHAIN)
        .bonuses(
            Bonus.flat(Stat.DEFENSE, 3),
            Bonus.flat(Stat.MOVE_SPEED, 0.2))
        .register();
    /**
     * The third tier's boots.
     */
    public static final ItemDef OBSIDIAN_BOOTS = ItemDef.builder("obsidian_boots")
        .sprite(Sprites.MISSING_ITEM)
        .type(ItemType.BOOTS)
        .rarity(Rarity.EPIC)
        .level(5)
        .set(ArmorSets.OBSIDIAN)
        .bonuses(
            Bonus.flat(Stat.DEFENSE, 5),
            Bonus.flat(Stat.MAX_HEALTH, 10))
        .register();
    private Boots() {
    }
}
