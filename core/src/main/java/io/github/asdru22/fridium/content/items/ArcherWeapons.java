package io.github.asdru22.fridium.content.items;

import io.github.asdru22.fridium.content.items.ItemDef.Bonus;
import io.github.asdru22.fridium.content.projectiles.ProjectileDef;
import io.github.asdru22.fridium.content.projectiles.Projectiles;
import io.github.asdru22.fridium.items.ItemType;
import io.github.asdru22.fridium.items.Rarity;
import io.github.asdru22.fridium.sprites.Sprites;
import io.github.asdru22.fridium.stats.Stat;

/**
 * Weapons that shoot arrows ({@link ItemDef#projectile}): no {@link ItemDef#shape}, since nothing is swung.
 * At one level every weapon of a class is about as strong as its common one: {@code WeaponStrengthTest} measures them.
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
            Bonus.flat(Stat.DAMAGE, 10),
            Bonus.flat(Stat.RANGE, 7),
            Bonus.flat(Stat.PROJECTILE_SPEED, 16),
            Bonus.flat(Stat.KNOCKBACK, 0.2),
            Bonus.flat(Stat.ATTACK_SPEED, 1.2))
        .register();

    /**
     * Slow, far-flying arrows that go through two foes and stop in the third: line them up.
     */
    public static final ItemDef LONGBOW = ItemDef.builder("longbow")
        .sprite(Sprites.ITEMS_LONGBOW)
        .type(ItemType.BOW)
        .rarity(Rarity.RARE)
        .ranged(Projectiles.ARROW.piercing(2))
        .described()
        .bonuses(
            Bonus.flat(Stat.DAMAGE, 18),
            Bonus.flat(Stat.RANGE, 10),
            Bonus.flat(Stat.PROJECTILE_SPEED, 20),
            Bonus.flat(Stat.KNOCKBACK, 0.4),
            Bonus.flat(Stat.ATTACK_SPEED, 0.7))
        .register();

    /**
     * Arrows that jump on from whom they hit to a foe near, twice ({@link ProjectileDef#jumps}): for foes that spread out.
     */
    public static final ItemDef RICOCHET_BOW = ItemDef.builder("ricochet_bow")
        .sprite(Sprites.ITEMS_RICOCHET_BOW)
        .type(ItemType.BOW)
        .rarity(Rarity.EPIC)
        .ranged(Projectiles.ARROW.jumping(2))
        .described()
        .bonuses(
            Bonus.flat(Stat.DAMAGE, 9),
            Bonus.flat(Stat.RANGE, 7),
            Bonus.flat(Stat.PROJECTILE_SPEED, 16),
            Bonus.flat(Stat.KNOCKBACK, 0.2),
            Bonus.flat(Stat.ATTACK_SPEED, 1.15))
        .register();

    /**
     * Shoots sunlight that flies straight through every foe on its way. Each shot takes mana, a little more than comes back
     * meanwhile, and with too little it does not shoot.
     */
    public static final ItemDef SUNPIERCER = ItemDef.builder("sunpiercer")
        .sprite(Sprites.ITEMS_SUNPIERCER)
        .type(ItemType.BOW)
        .rarity(Rarity.LEGENDARY)
        .ranged(Projectiles.SUNBEAM)
        .described()
        .bonuses(
            Bonus.flat(Stat.DAMAGE, 11),
            Bonus.flat(Stat.RANGE, 8),
            Bonus.flat(Stat.PROJECTILE_SPEED, 18),
            Bonus.flat(Stat.KNOCKBACK, 0.2),
            Bonus.flat(Stat.ATTACK_SPEED, 1),
            Bonus.flat(Stat.ATTACK_MANA_COST, 6))
        .register();

    private ArcherWeapons() {
    }
}
