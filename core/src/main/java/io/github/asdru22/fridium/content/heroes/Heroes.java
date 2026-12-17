package io.github.asdru22.fridium.content.heroes;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.components.combat.MeleeAttackComponent;
import io.github.asdru22.fridium.components.combat.RangedAttackComponent;
import io.github.asdru22.fridium.content.Registry;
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
    public static final HeroDef WARRIOR = HeroDef.of(HeroClass.WARRIOR, Sprites.CHARACTERS_WARRIOR, Sprites.UI_CURSOR_WARRIOR,
        Set.of(ItemType.SWORD, ItemType.SPEAR), Sprites.INVENTORY_WEAPON_WARRIOR,
        Map.of(Stat.MAX_HEALTH, 100.0,
            Stat.DAMAGE, 0.0,
            Stat.CRIT_CHANCE, 0.2,
            Stat.CRIT_MULTIPLIER, 1.2,
            Stat.MOVE_SPEED, 3.5,
            Stat.MAX_MANA, 80.0,
            Stat.MANA_REGEN, 5.0),
        Hit.Kind.MELEE,
        (hero, inventory) -> hero.addComponent(MeleeAttackComponent.class, new MeleeAttackComponent(inventory.weapon().orElse(null))));
    /**
     * Shoots arrows toward the mouse on left click; frailer than the warrior, and cannot shoot without a bow equipped.
     * The bow's stats set how far arrows fly, how hard they push and how fast they are shot.
     */
    public static final HeroDef ARCHER = HeroDef.of(HeroClass.ARCHER, Sprites.CHARACTERS_ARCHER, Sprites.UI_CURSOR_ARCHER,
        Set.of(ItemType.BOW), Sprites.INVENTORY_WEAPON_ARCHER,
        Map.of(
            Stat.MAX_HEALTH, 70.0,
            Stat.DAMAGE, 0.0,
            Stat.CRIT_CHANCE, 0.3,
            Stat.CRIT_MULTIPLIER, 1.5,
            Stat.MOVE_SPEED, 3.8,
            Stat.MAX_MANA, 100.0,
            Stat.MANA_REGEN, 5.0),
        Hit.Kind.RANGED,
        // Arrows fly at 16 tiles per second.
        (hero, inventory) -> hero.addComponent(RangedAttackComponent.class, new RangedAttackComponent(16)));

    private Heroes() {
    }

    /**
     * The hero a player gets for {@code heroClass}.
     */
    public static HeroDef of(HeroClass heroClass) {
        return REGISTRY.get(heroClass);
    }
}
