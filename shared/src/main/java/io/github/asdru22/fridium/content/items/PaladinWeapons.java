package io.github.asdru22.fridium.content.items;

import io.github.asdru22.fridium.combat.AttackShape;
import io.github.asdru22.fridium.combat.perks.BloodPrice;
import io.github.asdru22.fridium.combat.perks.SwingAgain;
import io.github.asdru22.fridium.combat.perks.WeaponHits;
import io.github.asdru22.fridium.content.items.ItemDef.Bonus;
import io.github.asdru22.fridium.content.progression.ItemGrowth;
import io.github.asdru22.fridium.items.ItemType;
import io.github.asdru22.fridium.items.Rarity;
import io.github.asdru22.fridium.sprites.Sprites;
import io.github.asdru22.fridium.stats.Stat;

import java.util.List;

/**
 * Weapons that swing or thrust: each has an {@link ItemDef#shape} that decides what its attacks hit.
 * At one level every weapon of a class is about as strong as its common one: {@code WeaponStrengthTest} measures them.
 */
public final class PaladinWeapons {
    /**
     * A plain sweep before the wielder.
     */
    public static final ItemDef DULL_SWORD = ItemDef.builder("dull_sword")
        .sprite(Sprites.ITEMS_DULL_SWORD)
        .type(ItemType.SWORD)
        .rarity(Rarity.COMMON)
        .melee(new AttackShape.Arc(110))
        .bonuses(
            Bonus.flat(Stat.DAMAGE, 10),
            Bonus.flat(Stat.RANGE, 1.5),
            Bonus.flat(Stat.KNOCKBACK, 0.3),
            Bonus.flat(Stat.ATTACK_SPEED, 1.1))
        .register();

    /**
     * A narrow thrust with a long reach, twice as fast as the {@link #DULL_SWORD}: for keeping foes at a distance.
     */
    public static final ItemDef SPEAR = ItemDef.builder("spear")
        .sprite(Sprites.ITEMS_SPEAR)
        .type(ItemType.SPEAR)
        .rarity(Rarity.RARE)
        .melee(new AttackShape.Line(0.6f))
        .described()
        .bonuses(
            Bonus.flat(Stat.DAMAGE, 5),
            Bonus.flat(Stat.RANGE, 3),
            Bonus.flat(Stat.KNOCKBACK, 0.4),
            Bonus.flat(Stat.ATTACK_SPEED, 2.1))
        .register();

    /**
     * A slow cleave more than half way around the wielder that shoves hard. A swing that kills makes the next one ready at
     * once ({@link SwingAgain}): for wading into a crowd of hurt foes.
     */
    public static final ItemDef WAR_AXE = ItemDef.builder("war_axe")
        .sprite(Sprites.ITEMS_WAR_AXE)
        .type(ItemType.SWORD)
        .rarity(Rarity.EPIC)
        .melee(new AttackShape.Arc(200))
        .perk(new WeaponHits(new SwingAgain()))
        .described()
        .bonuses(
            Bonus.flat(Stat.DAMAGE, 17),
            Bonus.flat(Stat.RANGE, 1.7),
            Bonus.flat(Stat.KNOCKBACK, 0.9),
            Bonus.flat(Stat.ATTACK_SPEED, 0.6))
        .register();

    /**
     * Hits half again as hard as the {@link #DULL_SWORD}, and pays with the wielder's health for each swing; a kill gives
     * back what two and a half cost ({@link BloodPrice}): good against many foes at once, deadly to its wielder against a
     * single one that lasts.
     */
    public static final ItemDef BLOOD_OATH = ItemDef.builder("blood_oath")
        .sprite(Sprites.ITEMS_BLOOD_OATH)
        .type(ItemType.SWORD)
        .rarity(Rarity.LEGENDARY)
        .melee(new AttackShape.Arc(110))
        .perks(level -> List.of(new WeaponHits(
            new BloodPrice(4 * ItemGrowth.health(level), 10 * ItemGrowth.health(level), 50))))
        .described()
        .bonuses(
            Bonus.flat(Stat.DAMAGE, 15),
            Bonus.flat(Stat.RANGE, 1.6),
            Bonus.flat(Stat.KNOCKBACK, 0.4),
            Bonus.flat(Stat.ATTACK_SPEED, 0.95))
        .register();

    private PaladinWeapons() {
    }
}
