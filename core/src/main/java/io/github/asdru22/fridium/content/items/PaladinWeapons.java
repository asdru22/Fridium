package io.github.asdru22.fridium.content.items;

import io.github.asdru22.fridium.combat.AttackShape;
import io.github.asdru22.fridium.content.items.ItemDef.Bonus;
import io.github.asdru22.fridium.items.ItemType;
import io.github.asdru22.fridium.items.Rarity;
import io.github.asdru22.fridium.sprites.Sprites;
import io.github.asdru22.fridium.stats.Stat;

/**
 * Weapons that swing or thrust: each has an {@link ItemDef#shape} that decides what its attacks hit.
 */
public final class PaladinWeapons {
    /**
     * A 120-degree sweep.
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
     * A narrow, long pierce that pushes harder than the {@link #DULL_SWORD}, and is faster: a thrust every 0.4 s.
     */
    public static final ItemDef SPEAR = ItemDef.builder("spear")
        .sprite(Sprites.MISSING_ITEM)
        .type(ItemType.SPEAR)
        .rarity(Rarity.RARE)
        .level(3)
        .melee(new AttackShape.Line(0.6f))
        .bonuses(
            Bonus.flat(Stat.RANGE, 3),
            Bonus.flat(Stat.DAMAGE, 1124),
            Bonus.flat(Stat.KNOCKBACK, 0.4),
            Bonus.flat(Stat.ATTACK_SPEED, 2.6))
        .register();

    private PaladinWeapons() {
    }
}
