package io.github.asdru22.fridium.content.items;

import io.github.asdru22.fridium.combat.AttackShape;
import io.github.asdru22.fridium.content.items.ItemDef.Bonus;
import io.github.asdru22.fridium.items.ItemType;
import io.github.asdru22.fridium.sprites.Sprites;
import io.github.asdru22.fridium.stats.Stat;

/**
 * Weapons that swing or thrust: each has an {@link ItemDef#shape} that decides what its attacks hit.
 */
public final class WarriorWeapons {
    /**
     * A 120-degree sweep.
     */
    public static final ItemDef DULL_SWORD = ItemDef.of("dull_sword", "Dull Sword", Sprites.ITEMS_DULL_SWORD, ItemType.SWORD,
            Bonus.flat(Stat.DAMAGE, 11),
            Bonus.flat(Stat.RANGE, 1.5),
            Bonus.flat(Stat.KNOCKBACK, 0.4),
            Bonus.flat(Stat.ATTACK_SPEED, 1.1))
        .withShape(new AttackShape.Arc(120));
    /**
     * A narrow, long pierce that pushes harder than the {@link #DULL_SWORD}, and is faster: a thrust every 0.4 s.
     */
    public static final ItemDef SPEAR = ItemDef.of("spear", "Spear", Sprites.MISSING, ItemType.SPEAR,
            Bonus.flat(Stat.RANGE, 3),
            Bonus.flat(Stat.KNOCKBACK, 0.4),
            Bonus.flat(Stat.ATTACK_SPEED, 0.66))
        .withShape(new AttackShape.Line(0.6f));

    private WarriorWeapons() {
    }
}
