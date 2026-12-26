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
    public static final ItemDef IRON_CHESTPLATE = ItemDef.builder("chestplate")
        .sprite(Sprites.MISSING_ITEM)
        .type(ItemType.CHESTPLATE)
        .rarity(Rarity.RARE)
        .level(1)
        .set(ArmorSets.IRON)
        .bonuses(
            Bonus.flat(Stat.DEFENSE, 4),
            Bonus.flat(Stat.MAX_HEALTH, 25))
        .register();

    /**
     * The second tier's body piece.
     */
    public static final ItemDef CHAIN_MAIL = ItemDef.builder("chain_mail")
        .sprite(Sprites.MISSING_ITEM)
        .type(ItemType.CHESTPLATE)
        .rarity(Rarity.RARE)
        .level(3)
        .set(ArmorSets.CHAIN)
        .bonuses(
            Bonus.flat(Stat.DEFENSE, 6),
            Bonus.flat(Stat.MAX_HEALTH, 30))
        .register();
    /**
     * The third tier's body piece.
     */
    public static final ItemDef OBSIDIAN_PLATE = ItemDef.builder("obsidian_plate")
        .sprite(Sprites.MISSING_ITEM)
        .type(ItemType.CHESTPLATE)
        .rarity(Rarity.EPIC)
        .level(5)
        .set(ArmorSets.OBSIDIAN)
        .bonuses(
            Bonus.flat(Stat.DEFENSE, 10),
            Bonus.flat(Stat.MAX_HEALTH, 45))
        .register();
    private Chestplates() {
    }
}
