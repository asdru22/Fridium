package io.github.asdru22.fridium.content.items;

import io.github.asdru22.fridium.combat.perks.Ignite;
import io.github.asdru22.fridium.combat.perks.ManaSurge;
import io.github.asdru22.fridium.combat.perks.WeaponHits;
import io.github.asdru22.fridium.content.items.ItemDef.Bonus;
import io.github.asdru22.fridium.content.progression.ItemGrowth;
import io.github.asdru22.fridium.content.projectiles.Projectiles;
import io.github.asdru22.fridium.items.ItemType;
import io.github.asdru22.fridium.items.Rarity;
import io.github.asdru22.fridium.sprites.Sprites;
import io.github.asdru22.fridium.stats.Stat;

import java.util.List;

/**
 * Staffs, the mage's weapons, which cast spells ({@link ItemDef#projectile}): no {@link ItemDef#shape}, since nothing
 * is swung. An attack takes the
 * {@link Stat#ATTACK_MANA_COST} mana the staff says, none for one that says none.
 * At one level every weapon of a class is about as strong as its common one: {@code WeaponStrengthTest} measures them.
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
            Bonus.flat(Stat.DAMAGE, 15),
            Bonus.flat(Stat.RANGE, 6),
            Bonus.flat(Stat.PROJECTILE_SPEED, 10),
            Bonus.flat(Stat.KNOCKBACK, 0.3),
            Bonus.flat(Stat.ATTACK_SPEED, 1),
            Bonus.flat(Stat.ATTACK_MANA_COST, 8))
        .register();

    /**
     * Quick, weak little sparks that cost no mana, so all of it is left for abilities. Short reach.
     */
    public static final ItemDef SPARK_WAND = ItemDef.builder("spark_wand")
        .sprite(Sprites.ITEMS_SPARK_WAND)
        .type(ItemType.STAFF)
        .rarity(Rarity.RARE)
        .ranged(Projectiles.BOLT)
        .described()
        .bonuses(
            Bonus.flat(Stat.DAMAGE, 6),
            Bonus.flat(Stat.RANGE, 4.5),
            Bonus.flat(Stat.PROJECTILE_SPEED, 14),
            Bonus.flat(Stat.KNOCKBACK, 0.1),
            Bonus.flat(Stat.ATTACK_SPEED, 2.2))
        .register();

    /**
     * A fireball that bursts on whoever it hits, and sets everyone in the burst alight ({@link Ignite}): for packs, which
     * burn on while the mage steps back.
     */
    public static final ItemDef EMBER_STAFF = ItemDef.builder("ember_staff")
        .sprite(Sprites.ITEMS_EMBER_STAFF)
        .type(ItemType.STAFF)
        .rarity(Rarity.EPIC)
        .ranged(Projectiles.FIREBALL.splash(1))
        .perks(level -> List.of(new WeaponHits(new Ignite(9 * ItemGrowth.damage(level)))))
        .described()
        .bonuses(
            Bonus.flat(Stat.DAMAGE, 9),
            Bonus.flat(Stat.RANGE, 6),
            Bonus.flat(Stat.PROJECTILE_SPEED, 9),
            Bonus.flat(Stat.KNOCKBACK, 0.4),
            Bonus.flat(Stat.ATTACK_SPEED, 0.85),
            Bonus.flat(Stat.ATTACK_MANA_COST, 9))
        .register();

    /**
     * Lightning that takes a share of the mana left and hits the harder for it ({@link ManaSurge}): a full mage opens with
     * blows none other has, an empty one is weak. {@link Stat#ATTACK_MANA_COST} is the least a shot takes.
     */
    public static final ItemDef STORM_STAFF = ItemDef.builder("storm_staff")
        .sprite(Sprites.ITEMS_STORM_STAFF)
        .type(ItemType.STAFF)
        .rarity(Rarity.LEGENDARY)
        .ranged(Projectiles.STORM)
        .perk(new WeaponHits(new ManaSurge(25, 6)))
        .described()
        .bonuses(
            Bonus.flat(Stat.DAMAGE, 9.5),
            Bonus.flat(Stat.RANGE, 7),
            Bonus.flat(Stat.PROJECTILE_SPEED, 18),
            Bonus.flat(Stat.KNOCKBACK, 0.3),
            Bonus.flat(Stat.ATTACK_SPEED, 1),
            Bonus.flat(Stat.ATTACK_MANA_COST, 4))
        .register();

    private MageWeapons() {
    }
}
