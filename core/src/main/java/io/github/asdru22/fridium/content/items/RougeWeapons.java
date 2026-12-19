package io.github.asdru22.fridium.content.items;

import io.github.asdru22.fridium.combat.AttackShape;
import io.github.asdru22.fridium.combat.Combo;
import io.github.asdru22.fridium.content.items.ItemDef.Bonus;
import io.github.asdru22.fridium.items.ItemType;
import io.github.asdru22.fridium.items.Rarity;
import io.github.asdru22.fridium.sprites.Sprites;
import io.github.asdru22.fridium.stats.Stat;

/**
 * Weapons that swing or thrust: each has an {@link ItemDef#shape} that decides what its attacks hit.
 */
public final class RougeWeapons {
    /**
     * An 80-degree sweep that strikes twice per click.
     */
    public static final ItemDef DAGGERS = ItemDef.builder("daggers")
        .sprite(Sprites.MISSING_ITEM)
        .type(ItemType.DAGGERS)
        .rarity(Rarity.COMMON)
        .melee(new AttackShape.Arc(80), Combo.of(0.1f, 100, 100))
        .bonuses(
            Bonus.flat(Stat.DAMAGE, 11),
            Bonus.flat(Stat.RANGE, 1.2),
            Bonus.flat(Stat.KNOCKBACK, 0.3),
            Bonus.flat(Stat.ATTACK_SPEED, 1.1))
        .register();


    private RougeWeapons() {
    }
}
