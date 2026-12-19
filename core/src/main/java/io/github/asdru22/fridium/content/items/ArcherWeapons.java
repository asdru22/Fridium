package io.github.asdru22.fridium.content.items;

import io.github.asdru22.fridium.content.items.ItemDef.Bonus;
import io.github.asdru22.fridium.content.projectiles.Projectiles;
import io.github.asdru22.fridium.items.ItemType;
import io.github.asdru22.fridium.items.Rarity;
import io.github.asdru22.fridium.sprites.Sprites;
import io.github.asdru22.fridium.stats.Stat;

/**
 * Weapons that shoot arrows ({@link ItemDef#projectile}): no {@link ItemDef#shape}, since nothing is swung.
 */
public final class ArcherWeapons {
    /**
     * {@link Stat#RANGE} is how far arrows fly, {@link Stat#PROJECTILE_SPEED} how fast, {@link Stat#KNOCKBACK} how
     * hard they push and {@link Stat#ATTACK_SPEED} how many are shot per second.
     */
    public static final ItemDef BOW = ItemDef.builder("bow")
        .sprite(Sprites.ITEMS_BOW)
        .type(ItemType.BOW)
        .rarity(Rarity.COMMON)
        .ranged(Projectiles.ARROW)
        .bonuses(
            Bonus.flat(Stat.DAMAGE, 9),
            Bonus.flat(Stat.RANGE, 7),
            Bonus.flat(Stat.PROJECTILE_SPEED, 16),
            Bonus.flat(Stat.KNOCKBACK, 0.2),
            Bonus.flat(Stat.ATTACK_SPEED, 1.2))
        .register();


    public static final ItemDef COOL_BOW = ItemDef.builder("cool_bow")
        .sprite(Sprites.ITEMS_BOW)
        .type(ItemType.BOW)
        .rarity(Rarity.MYTHIC)
        .ranged(Projectiles.ARROW)
        .bonuses(
            Bonus.flat(Stat.DAMAGE, 8),
            Bonus.flat(Stat.RANGE, 7),
            Bonus.flat(Stat.PROJECTILE_SPEED, 16),
            Bonus.flat(Stat.KNOCKBACK, 0.2),
            Bonus.flat(Stat.ATTACK_SPEED, 1.2),
            Bonus.flat(Stat.MANA_REGEN, 100),
            Bonus.flat(Stat.ABILITY_DAMAGE, 100),
            Bonus.flat(Stat.LIGHT_BEAM_BOUNCES, 40))
        .register();

    private ArcherWeapons() {
    }
}
