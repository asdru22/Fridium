package io.github.asdru22.fridium.content.items;

import io.github.asdru22.fridium.content.items.ItemDef.Bonus;
import io.github.asdru22.fridium.content.projectiles.Projectiles;
import io.github.asdru22.fridium.items.ItemType;
import io.github.asdru22.fridium.items.Rarity;
import io.github.asdru22.fridium.sprites.Sprites;
import io.github.asdru22.fridium.stats.Stat;

/**
 * Staffs, the mage's weapons, which cast spells ({@link ItemDef#projectile}): no {@link ItemDef#shape}, since nothing
 * is swung. Each attack takes
 * {@link Stat#ATTACK_MANA_COST} mana.
 */
public final class MageWeapons {
    /**
     * Casts a basic fireball. {@link Stat#RANGE} is how far fireballs fly, {@link Stat#PROJECTILE_SPEED} how fast (slower
     * than arrows, so they read as heavier), {@link Stat#KNOCKBACK} how hard they push,
     * {@link Stat#ATTACK_SPEED} how many are cast per second and {@link Stat#ATTACK_MANA_COST} the mana each takes.
     * Hits harder and slower than a bow, paid for in mana.
     */
    public static final ItemDef CROOKED_STAFF = ItemDef.builder("crooked_staff")
        .sprite(Sprites.ITEMS_CROOKED_STAFF)
        .type(ItemType.STAFF)
        .rarity(Rarity.COMMON)
        .ranged(Projectiles.FIREBALL)
        .bonuses(
            Bonus.flat(Stat.DAMAGE, 12),
            Bonus.flat(Stat.RANGE, 6),
            Bonus.flat(Stat.PROJECTILE_SPEED, 10),
            Bonus.flat(Stat.KNOCKBACK, 0.3),
            Bonus.flat(Stat.ATTACK_SPEED, 1),
            Bonus.flat(Stat.ATTACK_MANA_COST, 8))
        .register();

    private MageWeapons() {
    }
}
