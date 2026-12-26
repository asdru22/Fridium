package io.github.asdru22.fridium.content.items;

import io.github.asdru22.fridium.content.items.ItemDef.Bonus;
import io.github.asdru22.fridium.content.projectiles.Projectiles;
import io.github.asdru22.fridium.items.ItemType;
import io.github.asdru22.fridium.items.Rarity;
import io.github.asdru22.fridium.sprites.Sprites;
import io.github.asdru22.fridium.stats.Stat;

/**
 * Staffs, the mage's weapons, which cast spells ({@link ItemDef#projectile}): no {@link ItemDef#shape}, since nothing
 * is swung. An attack takes the
 * {@link Stat#ATTACK_MANA_COST} mana the staff says, none for one that says none.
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


    /**
     * A fireball that bursts on whoever it hits and burns those beside them: for packs, at a price in mana.
     */
    public static final ItemDef EMBER_STAFF = ItemDef.builder("ember_staff")
        .sprite(Sprites.MISSING_ITEM)
        .type(ItemType.STAFF)
        .rarity(Rarity.RARE)
        .level(3)
        .ranged(Projectiles.FIREBALL.splash(1.2f))
        .lore()
        .bonuses(
            Bonus.flat(Stat.DAMAGE, 16),
            Bonus.flat(Stat.RANGE, 6),
            Bonus.flat(Stat.PROJECTILE_SPEED, 9),
            Bonus.flat(Stat.KNOCKBACK, 0.4),
            Bonus.flat(Stat.ATTACK_SPEED, 0.9),
            Bonus.flat(Stat.ATTACK_MANA_COST, 11))
        .register();
    /**
     * Lances of light that fly straight through a whole line of foes.
     */
    public static final ItemDef STORM_STAFF = ItemDef.builder("storm_staff")
        .sprite(Sprites.MISSING_ITEM)
        .type(ItemType.STAFF)
        .rarity(Rarity.LEGENDARY)
        .level(5)
        .ranged(Projectiles.LIGHT_BEAM)
        .lore()
        .bonuses(
            Bonus.flat(Stat.DAMAGE, 24),
            Bonus.flat(Stat.RANGE, 8),
            Bonus.flat(Stat.PROJECTILE_SPEED, 18),
            Bonus.flat(Stat.KNOCKBACK, 0.3),
            Bonus.flat(Stat.ATTACK_SPEED, 1),
            Bonus.flat(Stat.ATTACK_MANA_COST, 12),
            Bonus.flat(Stat.MAX_MANA, 20))
        .register();
    /**
     * Quick little sparks that cost no mana, so all of it is left for abilities. Short reach.
     */
    public static final ItemDef SPARK_WAND = ItemDef.builder("spark_wand")
        .sprite(Sprites.MISSING_ITEM)
        .type(ItemType.STAFF)
        .rarity(Rarity.RARE)
        .level(5)
        .ranged(Projectiles.BOLT)
        .lore()
        .bonuses(
            Bonus.flat(Stat.DAMAGE, 7),
            Bonus.flat(Stat.RANGE, 5),
            Bonus.flat(Stat.PROJECTILE_SPEED, 14),
            Bonus.flat(Stat.KNOCKBACK, 0.1),
            Bonus.flat(Stat.ATTACK_SPEED, 2.4))
        .register();

    private MageWeapons() {
    }
}
