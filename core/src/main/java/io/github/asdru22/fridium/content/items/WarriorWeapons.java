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
public final class WarriorWeapons {
    /**
     * A 120-degree sweep.
     */
    public static final ItemDef DULL_SWORD = ItemDef.weapon("dull_sword", Sprites.ITEMS_DULL_SWORD,
        ItemType.SWORD, Rarity.COMMON, new AttackShape.Arc(110),
        Bonus.flat(Stat.DAMAGE, 11),
        Bonus.flat(Stat.RANGE, 1.5),
        Bonus.flat(Stat.KNOCKBACK, 0.3),
        Bonus.flat(Stat.ATTACK_SPEED, 1.1));
    /**
     * A narrow, long pierce that pushes harder than the {@link #DULL_SWORD}, and is faster: a thrust every 0.4 s.
     */
    public static final ItemDef SPEAR = ItemDef.weapon("spear", Sprites.MISSING_ITEM,
        ItemType.SPEAR, Rarity.RARE, 3, new AttackShape.Line(0.6f),
        Bonus.flat(Stat.RANGE, 3),
        Bonus.flat(Stat.DAMAGE, 1124),
        Bonus.flat(Stat.KNOCKBACK, 0.4),
        Bonus.flat(Stat.ATTACK_SPEED, 0.66));

    private WarriorWeapons() {
    }
}
