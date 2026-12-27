package io.github.asdru22.fridium.content.items;

import io.github.asdru22.fridium.content.items.ItemDef.Bonus;
import io.github.asdru22.fridium.content.sets.ArmorSets;
import io.github.asdru22.fridium.items.ItemType;
import io.github.asdru22.fridium.items.Rarity;
import io.github.asdru22.fridium.sprites.Sprites;
import io.github.asdru22.fridium.stats.Stat;

/**
 * Every piece of armor, set by set: a helmet, a chestplate and boots for each of {@link ArmorSets}, about as strong as one
 * another at one level whatever their rarity. A piece gives health, which grows with its level, half of a set's from the
 * chestplate, and its share of the set's own stats, which do not: so those are shares of something
 * (percents, chances, defense) or have to do with mana or speed, which do not grow either.
 */
public final class Armor {
    /**
     * For the front line: every piece adds defense.
     */
    public static final ItemDef IRONCLAD_HELMET = ItemDef.builder("ironclad_helmet")
        .sprite(Sprites.ITEMS_IRONCLAD_HELMET)
        .type(ItemType.HELMET)
        .rarity(Rarity.RARE)
        .set(ArmorSets.IRONCLAD)
        .bonuses(
            Bonus.flat(Stat.MAX_HEALTH, 10),
            Bonus.flat(Stat.DEFENSE, 4))
        .register();
    public static final ItemDef IRONCLAD_CHESTPLATE = ItemDef.builder("ironclad_chestplate")
        .sprite(Sprites.ITEMS_IRONCLAD_CHESTPLATE)
        .type(ItemType.CHESTPLATE)
        .rarity(Rarity.RARE)
        .set(ArmorSets.IRONCLAD)
        .bonuses(
            Bonus.flat(Stat.MAX_HEALTH, 18),
            Bonus.flat(Stat.DEFENSE, 7))
        .register();
    public static final ItemDef IRONCLAD_BOOTS = ItemDef.builder("ironclad_boots")
        .sprite(Sprites.ITEMS_IRONCLAD_BOOTS)
        .type(ItemType.BOOTS)
        .rarity(Rarity.RARE)
        .set(ArmorSets.IRONCLAD)
        .bonuses(
            Bonus.flat(Stat.MAX_HEALTH, 8),
            Bonus.flat(Stat.DEFENSE, 4))
        .register();

    /**
     * For who casts a lot: mana comes back faster and abilities are ready sooner.
     */
    public static final ItemDef TEMPLAR_HELMET = ItemDef.builder("templar_helmet")
        .sprite(Sprites.ITEMS_TEMPLAR_HELMET)
        .type(ItemType.HELMET)
        .rarity(Rarity.EPIC)
        .set(ArmorSets.TEMPLAR)
        .bonuses(
            Bonus.flat(Stat.MAX_HEALTH, 10),
            Bonus.flat(Stat.MANA_REGEN, 0.5),
            Bonus.flat(Stat.COOLDOWN_REDUCTION, 4))
        .register();
    public static final ItemDef TEMPLAR_CHESTPLATE = ItemDef.builder("templar_chestplate")
        .sprite(Sprites.ITEMS_TEMPLAR_CHESTPLATE)
        .type(ItemType.CHESTPLATE)
        .rarity(Rarity.EPIC)
        .set(ArmorSets.TEMPLAR)
        .bonuses(
            Bonus.flat(Stat.MAX_HEALTH, 18),
            Bonus.flat(Stat.MANA_REGEN, 1),
            Bonus.flat(Stat.COOLDOWN_REDUCTION, 7))
        .register();
    public static final ItemDef TEMPLAR_BOOTS = ItemDef.builder("templar_boots")
        .sprite(Sprites.ITEMS_TEMPLAR_BOOTS)
        .type(ItemType.BOOTS)
        .rarity(Rarity.EPIC)
        .set(ArmorSets.TEMPLAR)
        .bonuses(
            Bonus.flat(Stat.MAX_HEALTH, 8),
            Bonus.flat(Stat.MANA_REGEN, 0.5),
            Bonus.flat(Stat.COOLDOWN_REDUCTION, 4))
        .register();

    /**
     * For single, well placed attacks from far away.
     */
    public static final ItemDef HUNTER_HELMET = ItemDef.builder("hunter_helmet")
        .sprite(Sprites.ITEMS_HUNTER_HELMET)
        .type(ItemType.HELMET)
        .rarity(Rarity.RARE)
        .set(ArmorSets.HUNTER)
        .bonuses(
            Bonus.flat(Stat.MAX_HEALTH, 10),
            Bonus.flat(Stat.CRIT_CHANCE, 0.02),
            Bonus.percent(Stat.RANGE, 4))
        .register();
    public static final ItemDef HUNTER_CHESTPLATE = ItemDef.builder("hunter_chestplate")
        .sprite(Sprites.ITEMS_HUNTER_CHESTPLATE)
        .type(ItemType.CHESTPLATE)
        .rarity(Rarity.RARE)
        .set(ArmorSets.HUNTER)
        .bonuses(
            Bonus.flat(Stat.MAX_HEALTH, 18),
            Bonus.flat(Stat.CRIT_CHANCE, 0.04),
            Bonus.percent(Stat.RANGE, 7))
        .register();
    public static final ItemDef HUNTER_BOOTS = ItemDef.builder("hunter_boots")
        .sprite(Sprites.ITEMS_HUNTER_BOOTS)
        .type(ItemType.BOOTS)
        .rarity(Rarity.RARE)
        .set(ArmorSets.HUNTER)
        .bonuses(
            Bonus.flat(Stat.MAX_HEALTH, 8),
            Bonus.flat(Stat.CRIT_CHANCE, 0.02),
            Bonus.percent(Stat.RANGE, 4))
        .register();

    /**
     * For attacking without pause and on the move. A little of either goes a long way: whoever is slightly faster than
     * what strikes at it is hit far less, so these are small.
     */
    public static final ItemDef GALE_HELMET = ItemDef.builder("gale_helmet")
        .sprite(Sprites.ITEMS_GALE_HELMET)
        .type(ItemType.HELMET)
        .rarity(Rarity.EPIC)
        .set(ArmorSets.GALE)
        .bonuses(
            Bonus.flat(Stat.MAX_HEALTH, 10),
            Bonus.percent(Stat.ATTACK_SPEED, 1),
            Bonus.percent(Stat.MOVE_SPEED, 1))
        .register();
    public static final ItemDef GALE_CHESTPLATE = ItemDef.builder("gale_chestplate")
        .sprite(Sprites.ITEMS_GALE_CHESTPLATE)
        .type(ItemType.CHESTPLATE)
        .rarity(Rarity.EPIC)
        .set(ArmorSets.GALE)
        .bonuses(
            Bonus.flat(Stat.MAX_HEALTH, 18),
            Bonus.percent(Stat.ATTACK_SPEED, 2),
            Bonus.percent(Stat.MOVE_SPEED, 1))
        .register();
    public static final ItemDef GALE_BOOTS = ItemDef.builder("gale_boots")
        .sprite(Sprites.ITEMS_GALE_BOOTS)
        .type(ItemType.BOOTS)
        .rarity(Rarity.EPIC)
        .set(ArmorSets.GALE)
        .bonuses(
            Bonus.flat(Stat.MAX_HEALTH, 8),
            Bonus.percent(Stat.ATTACK_SPEED, 1),
            Bonus.percent(Stat.MOVE_SPEED, 1))
        .register();

    /**
     * For turns of abilities and attacks. Ability damage in percent, as what it is a share of grows with the weapon.
     */
    public static final ItemDef SPELLBLADE_HELMET = ItemDef.builder("spellblade_helmet")
        .sprite(Sprites.ITEMS_SPELLBLADE_HELMET)
        .type(ItemType.HELMET)
        .rarity(Rarity.RARE)
        .set(ArmorSets.SPELLBLADE)
        .bonuses(
            Bonus.flat(Stat.MAX_HEALTH, 10),
            Bonus.percent(Stat.ABILITY_DAMAGE, 5),
            Bonus.flat(Stat.MANA_REGEN, 0.5))
        .register();
    public static final ItemDef SPELLBLADE_CHESTPLATE = ItemDef.builder("spellblade_chestplate")
        .sprite(Sprites.ITEMS_SPELLBLADE_CHESTPLATE)
        .type(ItemType.CHESTPLATE)
        .rarity(Rarity.RARE)
        .set(ArmorSets.SPELLBLADE)
        .bonuses(
            Bonus.flat(Stat.MAX_HEALTH, 18),
            Bonus.percent(Stat.ABILITY_DAMAGE, 10),
            Bonus.flat(Stat.MANA_REGEN, 1))
        .register();
    public static final ItemDef SPELLBLADE_BOOTS = ItemDef.builder("spellblade_boots")
        .sprite(Sprites.ITEMS_SPELLBLADE_BOOTS)
        .type(ItemType.BOOTS)
        .rarity(Rarity.RARE)
        .set(ArmorSets.SPELLBLADE)
        .bonuses(
            Bonus.flat(Stat.MAX_HEALTH, 8),
            Bonus.percent(Stat.ABILITY_DAMAGE, 5),
            Bonus.flat(Stat.MANA_REGEN, 0.5))
        .register();

    /**
     * Half the health of the others, and a lot of mana, which its bonus defends with.
     */
    public static final ItemDef VOID_HELMET = ItemDef.builder("void_helmet")
        .sprite(Sprites.ITEMS_VOID_HELMET)
        .type(ItemType.HELMET)
        .rarity(Rarity.EPIC)
        .set(ArmorSets.VOID)
        .bonuses(
            Bonus.flat(Stat.MAX_HEALTH, 5),
            Bonus.flat(Stat.MAX_MANA, 15))
        .register();
    public static final ItemDef VOID_CHESTPLATE = ItemDef.builder("void_chestplate")
        .sprite(Sprites.ITEMS_VOID_CHESTPLATE)
        .type(ItemType.CHESTPLATE)
        .rarity(Rarity.EPIC)
        .set(ArmorSets.VOID)
        .bonuses(
            Bonus.flat(Stat.MAX_HEALTH, 9),
            Bonus.flat(Stat.MAX_MANA, 30))
        .register();
    public static final ItemDef VOID_BOOTS = ItemDef.builder("void_boots")
        .sprite(Sprites.ITEMS_VOID_BOOTS)
        .type(ItemType.BOOTS)
        .rarity(Rarity.EPIC)
        .set(ArmorSets.VOID)
        .bonuses(
            Bonus.flat(Stat.MAX_HEALTH, 4),
            Bonus.flat(Stat.MAX_MANA, 15))
        .register();

    /**
     * For not being hit at all: quicker on its feet, the boots most.
     */
    public static final ItemDef SHADOW_HELMET = ItemDef.builder("shadow_helmet")
        .sprite(Sprites.ITEMS_SHADOW_HELMET)
        .type(ItemType.HELMET)
        .rarity(Rarity.RARE)
        .set(ArmorSets.SHADOW)
        .bonuses(
            Bonus.flat(Stat.MAX_HEALTH, 10),
            Bonus.flat(Stat.DODGE_CHANCE, 0.03),
            Bonus.percent(Stat.MOVE_SPEED, 1))
        .register();
    public static final ItemDef SHADOW_CHESTPLATE = ItemDef.builder("shadow_chestplate")
        .sprite(Sprites.ITEMS_SHADOW_CHESTPLATE)
        .type(ItemType.CHESTPLATE)
        .rarity(Rarity.RARE)
        .set(ArmorSets.SHADOW)
        .bonuses(
            Bonus.flat(Stat.MAX_HEALTH, 18),
            Bonus.flat(Stat.DODGE_CHANCE, 0.06),
            Bonus.percent(Stat.MOVE_SPEED, 2))
        .register();
    public static final ItemDef SHADOW_BOOTS = ItemDef.builder("shadow_boots")
        .sprite(Sprites.ITEMS_SHADOW_BOOTS)
        .type(ItemType.BOOTS)
        .rarity(Rarity.RARE)
        .set(ArmorSets.SHADOW)
        .bonuses(
            Bonus.flat(Stat.MAX_HEALTH, 8),
            Bonus.flat(Stat.DODGE_CHANCE, 0.03),
            Bonus.percent(Stat.MOVE_SPEED, 3))
        .register();

    /**
     * For critical hits, more of them and harder ones.
     */
    public static final ItemDef CUTTHROAT_HELMET = ItemDef.builder("cutthroat_helmet")
        .sprite(Sprites.ITEMS_CUTTHROAT_HELMET)
        .type(ItemType.HELMET)
        .rarity(Rarity.EPIC)
        .set(ArmorSets.CUTTHROAT)
        .bonuses(
            Bonus.flat(Stat.MAX_HEALTH, 10),
            Bonus.flat(Stat.CRIT_CHANCE, 0.03),
            Bonus.flat(Stat.CRIT_MULTIPLIER, 0.1))
        .register();
    public static final ItemDef CUTTHROAT_CHESTPLATE = ItemDef.builder("cutthroat_chestplate")
        .sprite(Sprites.ITEMS_CUTTHROAT_CHESTPLATE)
        .type(ItemType.CHESTPLATE)
        .rarity(Rarity.EPIC)
        .set(ArmorSets.CUTTHROAT)
        .bonuses(
            Bonus.flat(Stat.MAX_HEALTH, 18),
            Bonus.flat(Stat.CRIT_CHANCE, 0.06),
            Bonus.flat(Stat.CRIT_MULTIPLIER, 0.2))
        .register();
    public static final ItemDef CUTTHROAT_BOOTS = ItemDef.builder("cutthroat_boots")
        .sprite(Sprites.ITEMS_CUTTHROAT_BOOTS)
        .type(ItemType.BOOTS)
        .rarity(Rarity.EPIC)
        .set(ArmorSets.CUTTHROAT)
        .bonuses(
            Bonus.flat(Stat.MAX_HEALTH, 8),
            Bonus.flat(Stat.CRIT_CHANCE, 0.03),
            Bonus.flat(Stat.CRIT_MULTIPLIER, 0.1))
        .register();

    private Armor() {
    }
}
