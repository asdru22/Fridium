package io.github.asdru22.fridium.content.items;

import io.github.asdru22.fridium.combat.AttackShape;
import io.github.asdru22.fridium.combat.Combo;
import io.github.asdru22.fridium.combat.perks.Momentum;
import io.github.asdru22.fridium.combat.perks.WeaponHits;
import io.github.asdru22.fridium.content.items.ItemDef.Bonus;
import io.github.asdru22.fridium.items.ItemType;
import io.github.asdru22.fridium.items.Rarity;
import io.github.asdru22.fridium.sprites.Sprites;
import io.github.asdru22.fridium.stats.Stat;

/**
 * Daggers of the rouge: quick, with a short reach. Each has an {@link ItemDef#shape} that decides what its attacks hit.
 * At one level every weapon of a class is about as strong as its common one: {@code WeaponStrengthTest} measures them.
 */
public final class RougeWeapons {
    /**
     * Two quick cuts per attack.
     */
    public static final ItemDef DAGGERS = ItemDef.builder("daggers")
        .sprite(Sprites.ITEMS_DAGGERS)
        .type(ItemType.DAGGERS)
        .rarity(Rarity.COMMON)
        .melee(new AttackShape.Arc(80), Combo.of(0.1f, 100, 100))
        .bonuses(
            Bonus.flat(Stat.DAMAGE, 6),
            Bonus.flat(Stat.RANGE, 1.2),
            Bonus.flat(Stat.KNOCKBACK, 0.3),
            Bonus.flat(Stat.ATTACK_SPEED, 1.1))
        .register();

    /**
     * A single narrow thrust, longer than other daggers reach, that crits half the time and hard.
     */
    public static final ItemDef STILETTO = ItemDef.builder("stiletto")
        .sprite(Sprites.ITEMS_STILETTO)
        .type(ItemType.DAGGERS)
        .rarity(Rarity.RARE)
        .melee(new AttackShape.Line(0.4f))
        .described()
        .bonuses(
            Bonus.flat(Stat.DAMAGE, 9),
            Bonus.flat(Stat.RANGE, 2),
            Bonus.flat(Stat.KNOCKBACK, 0.1),
            Bonus.flat(Stat.ATTACK_SPEED, 0.95),
            Bonus.flat(Stat.CRIT_CHANCE, 0.35),
            Bonus.flat(Stat.CRIT_MULTIPLIER, 0.8))
        .register();

    /**
     * Three bites, the last of which always crits: worth most on a foe that stays for all three.
     */
    public static final ItemDef FANGS = ItemDef.builder("fangs")
        .sprite(Sprites.ITEMS_FANGS)
        .type(ItemType.DAGGERS)
        .rarity(Rarity.EPIC)
        .melee(new AttackShape.Arc(80), Combo.of(0.12f, 70, 70, 100).lastCritting())
        .described()
        .bonuses(
            Bonus.flat(Stat.DAMAGE, 6),
            Bonus.flat(Stat.RANGE, 1.2),
            Bonus.flat(Stat.KNOCKBACK, 0.3),
            Bonus.flat(Stat.ATTACK_SPEED, 0.7),
            Bonus.flat(Stat.CRIT_MULTIPLIER, 0.5))
        .register();

    /**
     * A spin that cuts everything around once. It starts slower than {@link #DAGGERS} and gets faster with each attack that
     * lands, until one hits nobody ({@link Momentum}): for staying among foes.
     */
    public static final ItemDef WHIRL_BLADES = ItemDef.builder("whirl_blades")
        .sprite(Sprites.ITEMS_WHIRL_BLADES)
        .type(ItemType.DAGGERS)
        .rarity(Rarity.LEGENDARY)
        .melee(new AttackShape.Arc(360))
        .perk(new WeaponHits(new Momentum(5)))
        .described()
        .bonuses(
            Bonus.flat(Stat.DAMAGE, 9),
            Bonus.flat(Stat.RANGE, 1.3),
            Bonus.flat(Stat.KNOCKBACK, 0.2),
            Bonus.flat(Stat.ATTACK_SPEED, 0.9))
        .register();

    private RougeWeapons() {
    }
}
