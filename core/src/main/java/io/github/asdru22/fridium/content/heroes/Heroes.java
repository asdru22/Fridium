package io.github.asdru22.fridium.content.heroes;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.components.combat.MeleeAttackComponent;
import io.github.asdru22.fridium.components.combat.RangedAttackComponent;
import io.github.asdru22.fridium.content.ActorSounds;
import io.github.asdru22.fridium.content.Registry;
import io.github.asdru22.fridium.content.items.ArcherWeapons;
import io.github.asdru22.fridium.content.items.MageWeapons;
import io.github.asdru22.fridium.content.items.PaladinWeapons;
import io.github.asdru22.fridium.content.items.RougeWeapons;
import io.github.asdru22.fridium.items.ItemType;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.sounds.Sounds;
import io.github.asdru22.fridium.sprites.Sprites;
import io.github.asdru22.fridium.stats.Stat;

/**
 * Every hero a player can pick. The abilities each casts come from its skill tree, not from here: a hero starts with
 * none. Nor has any damage of its own: all of it is the weapon's, so all of it grows with the weapon's level, and quick
 * weapons, whose blows are small, do not live off a fixed amount that fades.
 */
public final class Heroes {
    /**
     * Declared before the constants: each registers itself here as {@link HeroBuilder#register} builds it. Every
     * {@link HeroClass} needs one.
     */
    static final Registry<HeroClass, HeroDef> REGISTRY = new Registry<>("hero", HeroDef::heroClass)
        .requiring(HeroClass.values());

    /**
     * Swings a sword on left click; cannot attack without a weapon equipped.
     */
    public static final HeroDef PALADIN = HeroDef.builder(HeroClass.PALADIN)
        .look(Sprites.CHARACTERS_PALADIN)
        .cursor(Sprites.UI_CURSOR_PALADIN)
        .weapons(ItemType.SWORD, ItemType.SPEAR)
        .weaponSlot(Sprites.INVENTORY_WEAPON_PALADIN)
        .starterWeapon(PaladinWeapons.DULL_SWORD)
        .stat(Stat.MAX_HEALTH, 90)
        .stat(Stat.DAMAGE, 0)
        .stat(Stat.CRIT_CHANCE, 0.2)
        .stat(Stat.CRIT_MULTIPLIER, 1.2)
        .stat(Stat.MOVE_SPEED, 3.5)
        .stat(Stat.MAX_MANA, 80)
        .stat(Stat.MANA_REGEN, 5)
        .attackKind(Hit.Kind.MELEE)
        .sounds(ActorSounds.hero(Sounds.ATTACK_SWORD))
        .attack((hero, inventory) -> hero.addComponent(MeleeAttackComponent.class,
            new MeleeAttackComponent(inventory.meleeWeapon().orElse(null))))
        .register();
    /**
     * Shoots arrows toward the mouse on left click; frailer than the paladin, and cannot shoot without a bow equipped.
     * The bow's stats set how far and fast arrows fly, how hard they push and how often they are shot.
     */
    public static final HeroDef ARCHER = HeroDef.builder(HeroClass.ARCHER)
        .look(Sprites.CHARACTERS_ARCHER)
        .cursor(Sprites.UI_CURSOR_ARCHER)
        .weapons(ItemType.BOW)
        .weaponSlot(Sprites.INVENTORY_WEAPON_ARCHER)
        .starterWeapon(ArcherWeapons.BOW)
        .stat(Stat.MAX_HEALTH, 70)
        .stat(Stat.DAMAGE, 0)
        .stat(Stat.CRIT_CHANCE, 0.25)
        .stat(Stat.CRIT_MULTIPLIER, 1.5)
        .stat(Stat.MOVE_SPEED, 3.8)
        .stat(Stat.MAX_MANA, 75)
        .stat(Stat.MANA_REGEN, 5)
        .attackKind(Hit.Kind.RANGED)
        .sounds(ActorSounds.hero(null))
        .attack((hero, inventory) -> hero.addComponent(RangedAttackComponent.class,
            new RangedAttackComponent(inventory.rangedWeapon().orElse(null))))
        .register();
    /**
     * Casts its staff's spell, a fireball for the basic staff, toward the mouse on left click; the frailest hero, with
     * the most mana. Cannot attack without a staff equipped. The staff's stats set how far and fast its spells fly and
     * how much mana each takes ({@link Stat#ATTACK_MANA_COST}): out of mana, it cannot attack.
     */
    public static final HeroDef MAGE = HeroDef.builder(HeroClass.MAGE)
        .look(Sprites.CHARACTERS_MAGE)
        .cursor(Sprites.UI_CURSOR_MAGE)
        .weapons(ItemType.STAFF)
        .weaponSlot(Sprites.INVENTORY_WEAPON_MAGE)
        .starterWeapon(MageWeapons.CROOKED_STAFF)
        .stat(Stat.MAX_HEALTH, 60)
        .stat(Stat.DAMAGE, 0)
        .stat(Stat.CRIT_CHANCE, 0.2)
        .stat(Stat.CRIT_MULTIPLIER, 1.25)
        .stat(Stat.MOVE_SPEED, 3.7)
        .stat(Stat.MAX_MANA, 120)
        .stat(Stat.MANA_REGEN, 7)
        .attackKind(Hit.Kind.MAGIC)
        .sounds(ActorSounds.hero(null))
        .attack((hero, inventory) -> hero.addComponent(RangedAttackComponent.class,
            new RangedAttackComponent(inventory.rangedWeapon().orElse(null))))
        .register();

    /**
     * Swings a sword on left click; cannot attack without a weapon equipped.
     */
    public static final HeroDef ROUGE = HeroDef.builder(HeroClass.ROUGE)
        .look(Sprites.CHARACTERS_ROUGE)
        .cursor(Sprites.UI_CURSOR_ROUGE)
        .weapons(ItemType.DAGGERS)
        .weaponSlot(Sprites.INVENTORY_WEAPON_ROUGE)
        .starterWeapon(RougeWeapons.DAGGERS)
        .stat(Stat.MAX_HEALTH, 65)
        .stat(Stat.DAMAGE, 0)
        .stat(Stat.CRIT_CHANCE, 0.15)
        .stat(Stat.CRIT_MULTIPLIER, 1.2)
        .stat(Stat.MOVE_SPEED, 3.5)
        .stat(Stat.MAX_MANA, 90)
        .stat(Stat.MANA_REGEN, 5)
        .attackKind(Hit.Kind.MELEE)
        .sounds(ActorSounds.hero(Sounds.ATTACK_DAGGERS))
        .attack((hero, inventory) -> hero.addComponent(MeleeAttackComponent.class,
            new MeleeAttackComponent(inventory.meleeWeapon().orElse(null))))
        .register();

    private Heroes() {
    }

    /**
     * The hero a player gets for {@code heroClass}.
     */
    public static HeroDef of(HeroClass heroClass) {
        return REGISTRY.get(heroClass);
    }
}
