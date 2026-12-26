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
        .sprite(Sprites.ITEMS_DAGGERS)
        .type(ItemType.DAGGERS)
        .rarity(Rarity.COMMON)
        .melee(new AttackShape.Arc(80), Combo.of(0.1f, 100, 100))
        .bonuses(
            Bonus.flat(Stat.DAMAGE, 5),
            Bonus.flat(Stat.RANGE, 1.2),
            Bonus.flat(Stat.KNOCKBACK, 0.3),
            Bonus.flat(Stat.ATTACK_SPEED, 1.1))
        .register();
    /**
     * Two light cuts and a deep third: worth most on a foe that stays for all three.
     */
    public static final ItemDef FANGS = ItemDef.builder("fangs")
        .sprite(Sprites.MISSING_ITEM)
        .type(ItemType.DAGGERS)
        .rarity(Rarity.RARE)
        .level(3)
        .melee(new AttackShape.Arc(90), Combo.of(0.12f, 60, 60, 140))
        .lore()
        .bonuses(
            Bonus.flat(Stat.DAMAGE, 6),
            Bonus.flat(Stat.RANGE, 1.2),
            Bonus.flat(Stat.KNOCKBACK, 0.3),
            Bonus.flat(Stat.ATTACK_SPEED, 1))
        .register();
    /**
     * A spin that cuts everything around twice: no need to aim when surrounded.
     */
    public static final ItemDef WHIRL_BLADES = ItemDef.builder("whirl_blades")
        .sprite(Sprites.MISSING_ITEM)
        .type(ItemType.DAGGERS)
        .rarity(Rarity.LEGENDARY)
        .level(5)
        .melee(new AttackShape.Arc(360), Combo.of(0.15f, 100, 100))
        .lore()
        .bonuses(
            Bonus.flat(Stat.DAMAGE, 10),
            Bonus.flat(Stat.RANGE, 1.3),
            Bonus.flat(Stat.KNOCKBACK, 0.4),
            Bonus.flat(Stat.ATTACK_SPEED, 1.1))
        .register();
    /**
     * A single narrow thrust at one foe that often strikes a vital spot.
     */
    public static final ItemDef STILETTO = ItemDef.builder("stiletto")
        .sprite(Sprites.MISSING_ITEM)
        .type(ItemType.DAGGERS)
        .rarity(Rarity.RARE)
        .level(5)
        .melee(new AttackShape.Line(0.4f))
        .lore()
        .bonuses(
            Bonus.flat(Stat.DAMAGE, 11),
            Bonus.flat(Stat.RANGE, 2),
            Bonus.flat(Stat.KNOCKBACK, 0.1),
            Bonus.flat(Stat.ATTACK_SPEED, 1.1),
            Bonus.flat(Stat.CRIT_CHANCE, 0.35),
            Bonus.flat(Stat.CRIT_MULTIPLIER, 0.8))
        .register();

    private RougeWeapons() {
    }
}
