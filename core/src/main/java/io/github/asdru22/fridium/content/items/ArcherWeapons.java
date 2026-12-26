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


    /**
     * Shoots bolts of light that fly straight through a line of foes. Its Light Beam bounces off a wall once.
     */
    public static final ItemDef COOL_BOW = ItemDef.builder("cool_bow")
        .sprite(Sprites.ITEMS_BOW)
        .type(ItemType.BOW)
        .rarity(Rarity.LEGENDARY)
        .level(5)
        .ranged(Projectiles.LIGHT_BEAM)
        .lore()
        .bonuses(
            Bonus.flat(Stat.DAMAGE, 17),
            Bonus.flat(Stat.RANGE, 8),
            Bonus.flat(Stat.PROJECTILE_SPEED, 18),
            Bonus.flat(Stat.KNOCKBACK, 0.2),
            Bonus.flat(Stat.ATTACK_SPEED, 1.3),
            Bonus.flat(Stat.MANA_REGEN, 3),
            Bonus.flat(Stat.ABILITY_DAMAGE, 8),
            Bonus.flat(Stat.LIGHT_BEAM_BOUNCES, 1))
        .register();
    /**
     * Slow, far-flying arrows that go through two foes and stop in the third: line them up.
     */
    public static final ItemDef LONGBOW = ItemDef.builder("longbow")
        .sprite(Sprites.MISSING_ITEM)
        .type(ItemType.BOW)
        .rarity(Rarity.RARE)
        .level(3)
        .ranged(Projectiles.ARROW.piercing(2))
        .lore()
        .bonuses(
            Bonus.flat(Stat.DAMAGE, 17),
            Bonus.flat(Stat.RANGE, 10),
            Bonus.flat(Stat.PROJECTILE_SPEED, 20),
            Bonus.flat(Stat.KNOCKBACK, 0.4),
            Bonus.flat(Stat.ATTACK_SPEED, 0.9))
        .register();
    /**
     * Arrows that glance off walls twice, to reach what hides behind a corner.
     */
    public static final ItemDef RICOCHET_BOW = ItemDef.builder("ricochet_bow")
        .sprite(Sprites.MISSING_ITEM)
        .type(ItemType.BOW)
        .rarity(Rarity.RARE)
        .level(5)
        .ranged(Projectiles.ARROW.bouncing(2))
        .lore()
        .bonuses(
            Bonus.flat(Stat.DAMAGE, 18),
            Bonus.flat(Stat.RANGE, 7),
            Bonus.flat(Stat.PROJECTILE_SPEED, 16),
            Bonus.flat(Stat.KNOCKBACK, 0.2),
            Bonus.flat(Stat.ATTACK_SPEED, 1.1))
        .register();

    private ArcherWeapons() {
    }
}
