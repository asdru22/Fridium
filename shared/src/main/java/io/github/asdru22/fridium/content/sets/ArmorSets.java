package io.github.asdru22.fridium.content.sets;

import io.github.asdru22.fridium.combat.perks.AttackTwice;
import io.github.asdru22.fridium.combat.perks.CritExecution;
import io.github.asdru22.fridium.combat.perks.EmpowerOnCast;
import io.github.asdru22.fridium.combat.perks.HealOnCast;
import io.github.asdru22.fridium.combat.perks.HideOnDodge;
import io.github.asdru22.fridium.combat.perks.ManaShield;
import io.github.asdru22.fridium.combat.perks.Patience;
import io.github.asdru22.fridium.combat.perks.StoreDamage;
import io.github.asdru22.fridium.combat.perks.WeaponHits;
import io.github.asdru22.fridium.content.Registry;
import io.github.asdru22.fridium.content.progression.ItemGrowth;
import io.github.asdru22.fridium.physics.ReachShape.Sphere;
import io.github.asdru22.fridium.progression.HeroClass;

import java.util.List;

/**
 * Every armor set in the game, two for each class, though anyone may wear them. Their pieces are in
 * {@link io.github.asdru22.fridium.content.items.Armor}. Sets name no items, so this class never touches the item groups:
 * items refer to it, not the reverse, and class initialization cannot loop.
 */
public final class ArmorSets {
    /**
     * Declared before the constants: each registers itself here as {@link ArmorSetDef#of} builds it.
     */
    static final Registry<String, ArmorSetDef> REGISTRY = new Registry<>("armor set", ArmorSetDef::id);

    /**
     * Part of the damage taken comes back in the next hit of the weapon.
     */
    public static final ArmorSetDef IRONCLAD = ArmorSetDef.of("ironclad", HeroClass.PALADIN,
        new WeaponHits(new StoreDamage(30)));

    /**
     * Abilities heal their caster and allies near, more at a higher level.
     */
    public static final ArmorSetDef TEMPLAR = ArmorSetDef.growing("templar", HeroClass.PALADIN,
        level -> new HealOnCast(6 * ItemGrowth.health(level), new Sphere(3)));

    /**
     * Holding back makes the next attack stronger.
     */
    public static final ArmorSetDef HUNTER = ArmorSetDef.of("hunter", HeroClass.ARCHER, new Patience(80, 2.5f));

    /**
     * Every sixth attack is made twice.
     */
    public static final ArmorSetDef GALE = ArmorSetDef.of("gale", HeroClass.ARCHER, new AttackTwice(6));

    /**
     * Abilities make the next hit of the weapon stronger.
     */
    public static final ArmorSetDef SPELLBLADE = ArmorSetDef.of("spellblade", HeroClass.MAGE,
        new WeaponHits(new EmpowerOnCast(60)));

    /**
     * Mana takes part of the damage, each point of it more at a higher level.
     */
    public static final ArmorSetDef VOID = ArmorSetDef.growing("void", HeroClass.MAGE,
        level -> new ManaShield(30, ItemGrowth.health(level)));

    /**
     * Whoever is dodged loses sight of its wearer.
     */
    public static final ArmorSetDef SHADOW = ArmorSetDef.of("shadow", HeroClass.ROUGE, new HideOnDodge(1.5f));

    /**
     * Critical hits finish off the badly hurt.
     */
    public static final ArmorSetDef CUTTHROAT = ArmorSetDef.of("cutthroat", HeroClass.ROUGE,
        new WeaponHits(new CritExecution(20, 50)));

    private ArmorSets() {
    }

    public static List<ArmorSetDef> all() {
        return REGISTRY.all();
    }
}
