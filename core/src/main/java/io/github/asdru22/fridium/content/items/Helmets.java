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
    public static final ItemDef IRON_HELMET = ItemDef.builder("helmet")
        .sprite(Sprites.MISSING_ITEM)
        .type(ItemType.HELMET)
        .rarity(Rarity.RARE)
        .level(1)
        .set(ArmorSets.IRON)
        .bonuses(
            Bonus.flat(Stat.DEFENSE, 2),
            Bonus.flat(Stat.MAX_HEALTH, 10))
        .register();

    /**
     * The second tier's head piece.
     */
    public static final ItemDef CHAIN_COIF = ItemDef.builder("chain_coif")
        .sprite(Sprites.MISSING_ITEM)
        .type(ItemType.HELMET)
        .rarity(Rarity.RARE)
        .level(3)
        .set(ArmorSets.CHAIN)
        .bonuses(
            Bonus.flat(Stat.DEFENSE, 3),
            Bonus.flat(Stat.MAX_HEALTH, 12))
        .register();
    /**
     * The third tier's head piece.
     */
    public static final ItemDef OBSIDIAN_HELM = ItemDef.builder("obsidian_helm")
        .sprite(Sprites.MISSING_ITEM)
        .type(ItemType.HELMET)
        .rarity(Rarity.EPIC)
        .level(5)
        .set(ArmorSets.OBSIDIAN)
        .bonuses(
            Bonus.flat(Stat.DEFENSE, 6),
            Bonus.flat(Stat.MAX_HEALTH, 20))
        .register();
    private Helmets() {
    }
}
