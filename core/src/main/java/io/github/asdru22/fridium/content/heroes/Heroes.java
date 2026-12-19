package io.github.asdru22.fridium.content.heroes;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.components.combat.MeleeAttackComponent;
import io.github.asdru22.fridium.components.combat.RangedAttackComponent;
import io.github.asdru22.fridium.content.Registry;
import io.github.asdru22.fridium.content.items.ArcherWeapons;
import io.github.asdru22.fridium.content.items.MageWeapons;
import io.github.asdru22.fridium.content.items.PaladinWeapons;
import io.github.asdru22.fridium.content.items.RougeWeapons;
import io.github.asdru22.fridium.items.ItemType;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.sprites.Sprites;
import io.github.asdru22.fridium.stats.Stat;

import java.util.Map;
import java.util.Set;

/**
 * Every hero a player can pick. The abilities each casts come from its skill tree, not from here: a hero starts with
 * none.
 */
public final class Heroes {
    /**
     * Declared before the constants: each registers itself here as {@link HeroDef#of} builds it. Every
     * {@link HeroClass} needs one.
     */
    static final Registry<HeroClass, HeroDef> REGISTRY = new Registry<>("hero", HeroDef::heroClass)
        .requiring(HeroClass.values());

    /**
     * Swings a sword on left click; cannot attack without a weapon equipped.
     */
    public static final HeroDef PALADIN = HeroDef.of(HeroClass.PALADIN, Sprites.CHARACTERS_PALADIN, Sprites.UI_CURSOR_PALADIN,
        Set.of(ItemType.SWORD, ItemType.SPEAR), Sprites.INVENTORY_WEAPON_PALADIN, PaladinWeapons.DULL_SWORD,
        Map.of(Stat.MAX_HEALTH, 90.0,
            Stat.DAMAGE, 0.0,
            Stat.CRIT_CHANCE, 0.2,
            Stat.CRIT_MULTIPLIER, 1.2,
            Stat.MOVE_SPEED, 3.5,
            Stat.MAX_MANA, 80.0,
            Stat.MANA_REGEN, 5.0),
        Hit.Kind.MELEE,
        (hero, inventory) -> hero.addComponent(MeleeAttackComponent.class, new MeleeAttackComponent(inventory.meleeWeapon().orElse(null))));
    /**
     * Shoots arrows toward the mouse on left click; frailer than the paladin, and cannot shoot without a bow equipped.
     * The bow's stats set how far and fast arrows fly, how hard they push and how often they are shot.
     */
    public static final HeroDef ARCHER = HeroDef.of(HeroClass.ARCHER, Sprites.CHARACTERS_ARCHER, Sprites.UI_CURSOR_ARCHER,
        Set.of(ItemType.BOW), Sprites.INVENTORY_WEAPON_ARCHER, ArcherWeapons.BOW,
        Map.of(
            Stat.MAX_HEALTH, 70.0,
            Stat.DAMAGE, 0.0,
            Stat.CRIT_CHANCE, 0.25,
            Stat.CRIT_MULTIPLIER, 1.5,
            Stat.MOVE_SPEED, 3.8,
            Stat.MAX_MANA, 100.0,
            Stat.MANA_REGEN, 5.0),
        Hit.Kind.RANGED,
        (hero, inventory) -> hero.addComponent(RangedAttackComponent.class,
            new RangedAttackComponent(inventory.rangedWeapon().orElse(null))));
    /**
     * Casts its staff's spell, a fireball for the basic staff, toward the mouse on left click; the frailest hero, with
     * the most mana. Cannot attack without a staff equipped. The staff's stats set how far and fast its spells fly and
     * how much mana each takes ({@link Stat#ATTACK_MANA_COST}): out of mana, it cannot attack.
     */
    public static final HeroDef MAGE = HeroDef.of(HeroClass.MAGE, Sprites.CHARACTERS_MAGE, Sprites.UI_CURSOR_MAGE,
        Set.of(ItemType.STAFF), Sprites.INVENTORY_WEAPON_MAGE, MageWeapons.STAFF,
        Map.of(
            Stat.MAX_HEALTH, 60.0,
            Stat.DAMAGE, 0.0,
            Stat.CRIT_CHANCE, 0.2,
            Stat.CRIT_MULTIPLIER, 1.25,
            Stat.MOVE_SPEED, 3.7,
            Stat.MAX_MANA, 120.0,
            Stat.MANA_REGEN, 7.0),
        Hit.Kind.MAGIC,
        (hero, inventory) -> hero.addComponent(RangedAttackComponent.class,
            new RangedAttackComponent(inventory.rangedWeapon().orElse(null))));

    /**
     * Swings a sword on left click; cannot attack without a weapon equipped.
     */
    public static final HeroDef ROUGE = HeroDef.of(HeroClass.ROUGE, Sprites.CHARACTERS_ROUGE, Sprites.UI_CURSOR_ROUGE,
        Set.of(ItemType.DAGGERS), Sprites.INVENTORY_WEAPON_ROUGE, RougeWeapons.DAGGERS,
        Map.of(Stat.MAX_HEALTH, 65.0,
            Stat.DAMAGE, 0.0,
            Stat.CRIT_CHANCE, 0.15,
            Stat.CRIT_MULTIPLIER, 1.2,
            Stat.MOVE_SPEED, 3.5,
            Stat.MAX_MANA, 70.0,
            Stat.MANA_REGEN, 5.0),
        Hit.Kind.MELEE,
        (hero, inventory) -> hero.addComponent(MeleeAttackComponent.class, new MeleeAttackComponent(inventory.meleeWeapon().orElse(null))));


    private Heroes() {
    }

    /**
     * The hero a player gets for {@code heroClass}.
     */
    public static HeroDef of(HeroClass heroClass) {
        return REGISTRY.get(heroClass);
    }
}
