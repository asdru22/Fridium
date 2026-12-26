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
            Bonus.flat(Stat.DAMAGE, 6),
            Bonus.flat(Stat.KNOCKBACK, 0.4),
            Bonus.flat(Stat.ATTACK_SPEED, 2.6))
        .register();

    /**
     * A slow cleave more than half way around the wielder that shoves hard: for wading into a crowd.
     */
    public static final ItemDef WAR_AXE = ItemDef.builder("war_axe")
        .sprite(Sprites.MISSING_ITEM)
        .type(ItemType.SWORD)
        .rarity(Rarity.LEGENDARY)
        .level(5)
        .melee(new AttackShape.Arc(200))
        .lore()
        .bonuses(
            Bonus.flat(Stat.DAMAGE, 32),
            Bonus.flat(Stat.RANGE, 1.7),
            Bonus.flat(Stat.KNOCKBACK, 0.9),
            Bonus.flat(Stat.ATTACK_SPEED, 0.7))
        .register();
    /**
     * A long, narrow swing that strikes, then strikes again for less: reach without giving up a second blow.
     */
    public static final ItemDef HALBERD = ItemDef.builder("halberd")
        .sprite(Sprites.MISSING_ITEM)
        .type(ItemType.SPEAR)
        .rarity(Rarity.RARE)
        .level(5)
        .melee(new AttackShape.Arc(50), Combo.of(0.25f, 100, 60))
        .lore()
        .bonuses(
            Bonus.flat(Stat.DAMAGE, 11),
            Bonus.flat(Stat.RANGE, 2.6),
            Bonus.flat(Stat.KNOCKBACK, 0.3),
            Bonus.flat(Stat.ATTACK_SPEED, 1.2))
        .register();

    private PaladinWeapons() {
    }
}
