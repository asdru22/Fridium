package io.github.asdru22.fridium.content.effects;

import io.github.asdru22.fridium.combat.effects.DropArrows;
import io.github.asdru22.fridium.combat.effects.FaceAim;
import io.github.asdru22.fridium.combat.effects.Hide;
import io.github.asdru22.fridium.combat.effects.KeepWhirling;
import io.github.asdru22.fridium.combat.effects.RaiseGuard;
import io.github.asdru22.fridium.combat.effects.RunBraceUpgrades;
import io.github.asdru22.fridium.combat.effects.SlowTime;
import io.github.asdru22.fridium.combat.effects.Stun;
import io.github.asdru22.fridium.combat.effects.TieShots;
import io.github.asdru22.fridium.combat.effects.WearArmor;
import io.github.asdru22.fridium.combat.perks.Momentum;
import io.github.asdru22.fridium.combat.perks.RainOnShot;
import io.github.asdru22.fridium.content.Registry;
import io.github.asdru22.fridium.content.abilities.TripwireAbility;
import io.github.asdru22.fridium.content.items.ItemDef.Bonus;
import io.github.asdru22.fridium.sounds.Sounds;
import io.github.asdru22.fridium.sprites.Sprites;
import io.github.asdru22.fridium.stats.Stat;

import java.util.Collection;

/**
 * Every effect in the game, one constant each, and {@link #get} for an id that arrived over the network. Add a new
 * effect as a constant here; it registers itself in {@link EffectBuilder#register}.
 */
public final class Effects {
    /**
     * Share of their usual speed at which foes and their projectiles go while {@link #SLOWED}.
     */
    public static final float SLOWED_PACE = 0.5f;
    /**
     * Declared before the constants: each registers itself here as {@link EffectBuilder#register} builds it.
     */
    static final Registry<String, EffectDef> REGISTRY = new Registry<>("effect", EffectDef::id);

    public static final EffectDef STRENGTH = EffectDef.builder("strength", Sprites.EFFECTS_STRENGTH)
        .bonus(Bonus.percent(Stat.DAMAGE, 25))
        .sound(Sounds.ABILITY_STRENGTH)
        .register();
    /**
     * Shows that a mob was taunted and chases its taunter alone; changes no stat. Given and ended with the taunt
     * ({@link io.github.asdru22.fridium.combat.Taunting}, {@link io.github.asdru22.fridium.systems.ai.AggroSystem}).
     */
    public static final EffectDef TAUNTED = EffectDef.builder("taunted", Sprites.EFFECTS_TAUNTED)
        .register();

    /**
     * Standing in a shield totem's dome ({@link io.github.asdru22.fridium.content.totems.Totems#SHIELD}): renewed while
     * inside, gone shortly after leaving.
     */
    public static final EffectDef SHIELDED = EffectDef.builder("shielded", Sprites.EFFECTS_BRACE)
        .bonus(Bonus.flat(Stat.DEFENSE, 5))
        .renewed()
        .register();

    /**
     * Braced by the paladin's Brace ability: +30 defense, and whatever its skills add to Brace.
     */
    public static final EffectDef BRACED = EffectDef.builder("braced", Sprites.EFFECTS_BRACE)
        .bonus(Bonus.flat(Stat.DEFENSE, 30))
        .rule(new RunBraceUpgrades())
        .sound(Sounds.ABILITY_BRACE)
        .register();

    /**
     * Behind the shield raised by Guard, the Bulwark's Brace: blocks hits from a third of the way around, where the hero
     * aims and faces, and walks 40% slower. Attacking ends it.
     */
    public static final EffectDef GUARDING = EffectDef.builder("guarding", Sprites.EFFECTS_BRACE)
        .bonus(Bonus.percent(Stat.MOVE_SPEED, -40))
        .rule(new RaiseGuard(120))
        .rule(new RunBraceUpgrades())
        .endedByAttack()
        .sound(Sounds.ABILITY_GUARD)
        .register();
    /**
     * Near a braced paladin with Shared Vigil ({@link io.github.asdru22.fridium.combat.upgrades.SharedVigil}): takes 15%
     * less damage. Renewed while near, gone shortly after.
     */
    public static final EffectDef VIGIL = EffectDef.builder("vigil", Sprites.EFFECTS_BRACE)
        .bonus(Bonus.flat(Stat.DAMAGE_TAKEN, -15))
        .renewed()
        .register();

    /**
     * Marked by the paladin's Judgement ({@link io.github.asdru22.fridium.content.abilities.JudgementAbility}): takes 20%
     * more damage from every hit.
     */
    public static final EffectDef MARKED = EffectDef.builder("marked", Sprites.EFFECTS_MARKED)
        .bonus(Bonus.flat(Stat.DAMAGE_TAKEN, 20))
        .sound(Sounds.ABILITY_JUDGEMENT)
        .register();

    /**
     * Marked by a paladin with Shaken Faith ({@link io.github.asdru22.fridium.combat.upgrades.ShakenFaith}): deals 15%
     * less damage, for as long as the mark.
     */
    public static final EffectDef SHAKEN = EffectDef.builder("shaken", Sprites.EFFECTS_SHAKEN)
        .bonus(Bonus.percent(Stat.DAMAGE, -15))
        .register();

    /**
     * After a leap of a paladin with Bodyguard ({@link io.github.asdru22.fridium.combat.upgrades.Bodyguard}), on it and
     * the ally it leapt to: attacks and abilities deal 25% more damage.
     */
    public static final EffectDef BODYGUARD = EffectDef.builder("bodyguard", Sprites.EFFECTS_BODYGUARD)
        .bonus(Bonus.percent(Stat.DAMAGE, 25))
        .bonus(Bonus.percent(Stat.ABILITY_DAMAGE, 25))
        .register();
    /**
     * Just hurt while wearing the {@link io.github.asdru22.fridium.content.enchantments.Enchantments#GETAWAY}
     * enchantment: walks 15% faster at a power of 1.
     */
    public static final EffectDef GETAWAY = EffectDef.builder("getaway", Sprites.EFFECTS_GETAWAY)
        .bonus(Bonus.percent(Stat.MOVE_SPEED, 15))
        .register();
    /**
     * Just hurt while wearing the {@link io.github.asdru22.fridium.content.enchantments.Enchantments#RIPOSTE}
     * enchantment: the next hit of the weapon does more, by the enchantment's level
     * ({@link io.github.asdru22.fridium.combat.perks.Riposte}), and ends it. Changes no stat.
     */
    public static final EffectDef RIPOSTE = EffectDef.builder("riposte", Sprites.EFFECTS_STRENGTH)
        .register();
    /**
     * Wearing the {@link io.github.asdru22.fridium.content.sets.ArmorSets#IRONCLAD} set and hurt a moment ago: its power is
     * the damage stored for the next hit of the weapon ({@link io.github.asdru22.fridium.combat.perks.StoreDamage}), which
     * ends it. Changes no stat.
     */
    public static final EffectDef RETALIATION = EffectDef.builder("retaliation", Sprites.EFFECTS_RETALIATION)
        .register();
    /**
     * Wearing the {@link io.github.asdru22.fridium.content.sets.ArmorSets#HUNTER} set and rested: the next attack does more
     * ({@link io.github.asdru22.fridium.combat.perks.Patience}) and ends it. Renewed all the time until then. Changes no stat.
     */
    public static final EffectDef STEADY_AIM = EffectDef.builder("steady_aim", Sprites.EFFECTS_STEADY_AIM)
        .renewed()
        .register();
    /**
     * Wearing the {@link io.github.asdru22.fridium.content.sets.ArmorSets#SPELLBLADE} set and just cast an ability: the next
     * hit of the weapon does more ({@link io.github.asdru22.fridium.combat.perks.EmpowerOnCast}) and ends it. Changes no stat.
     */
    public static final EffectDef SPELLBLADE = EffectDef.builder("spellblade", Sprites.EFFECTS_SPELLBLADE)
        .register();
    /**
     * Used a {@link io.github.asdru22.fridium.content.items.Artefacts#SWIFT_FEATHER}: walks 50% faster.
     */
    public static final EffectDef SWIFT = EffectDef.builder("swift", Sprites.EFFECTS_SWIFT)
        .bonus(Bonus.percent(Stat.MOVE_SPEED, 50))
        .sound(Sounds.ABILITY_DASH)
        .register();
    /**
     * On a foe in the field of an {@link io.github.asdru22.fridium.content.items.Artefacts#HOURGLASS}: walks, waits and
     * winds up at {@link #SLOWED_PACE} of its speed. Renewed all the time.
     */
    public static final EffectDef SLOWED = EffectDef.builder("slowed", Sprites.EFFECTS_SLOWED)
        .rule(new SlowTime(SLOWED_PACE))
        .renewed()
        .register();
    /**
     * Set alight by an Ember Staff ({@link io.github.asdru22.fridium.combat.perks.Ignite}): burns for a while, as its
     * {@link io.github.asdru22.fridium.components.combat.BurningComponent} says. Changes no stat, only shows it.
     */
    public static final EffectDef BURNING = EffectDef.builder("burning", Sprites.EFFECTS_BURNING)
        .register();
    /**
     * Whirl Blades keep hitting ({@link io.github.asdru22.fridium.combat.perks.Momentum}): attacks faster, by as many
     * steps as its power says.
     */
    public static final EffectDef WHIRLING = EffectDef.builder("whirling", Sprites.EFFECTS_WHIRLING)
        .bonus(Bonus.percent(Stat.ATTACK_SPEED, Momentum.FASTER))
        .rule(new KeepWhirling())
        .register();
    /**
     * Foes do not notice whoever has it, as long as it lasts: mobs stop chasing and striking it unless it hit them first,
     * and enemy totems pass it by. Hits still land on it, splash included, and allies' effects still reach it.
     */
    public static final EffectDef INVISIBLE = EffectDef.builder("invisible", Sprites.EFFECTS_INVISIBLE)
        .rule(new Hide())
        .sound(Sounds.ABILITY_VANISH)
        .register();

    /**
     * On a boss while a pillar of its arena stands: hits from the front do 35% of their damage. Renewed all the time.
     */
    public static final EffectDef ARMORED = EffectDef.builder("armored", Sprites.EFFECTS_BRACE)
        .rule(new WearArmor(0.35))
        .renewed()
        .register();
    /**
     * On a boss with no pillar left: deals 25% more damage, walks 35% faster and waits 30% less between its attacks.
     * Renewed all the time.
     */
    public static final EffectDef ENRAGED = EffectDef.builder("enraged", Sprites.EFFECTS_ENRAGED)
        .bonus(Bonus.percent(Stat.DAMAGE, 25))
        .bonus(Bonus.percent(Stat.MOVE_SPEED, 35))
        .bonus(Bonus.flat(Stat.COOLDOWN_REDUCTION, 30))
        .sound(Sounds.ABILITY_STRENGTH)
        .renewed()
        .register();
    /**
     * On a boss that ran into a pillar, or a foe caught by an archer's Ambush
     * ({@link io.github.asdru22.fridium.combat.upgrades.Ambush}): stands still, its guard down, and takes 50% more damage.
     */
    public static final EffectDef STUNNED = EffectDef.builder("stunned", Sprites.EFFECTS_STUNNED)
        .bonus(Bonus.flat(Stat.DAMAGE_TAKEN, 50))
        .rule(new Stun())
        .register();
    /**
     * On a mob that calls others to its side, until they come.
     */
    public static final EffectDef CALLING = EffectDef.builder("calling", Sprites.EFFECTS_CALLING)
        .sound(Sounds.ABILITY_TAUNT)
        .register();

    /**
     * Cast Tripwire ({@link io.github.asdru22.fridium.content.abilities.TripwireAbility}): the next two shots get a wire
     * between them, and the second ends it. Changes no stat.
     */
    public static final EffectDef TRIPWIRE = EffectDef.builder("tripwire", Sprites.EFFECTS_TRIPWIRE)
        .rule(new TieShots(TripwireAbility.SHOTS, () -> Effects.TRIPWIRE))
        .sound(Sounds.ABILITY_TRIPWIRE)
        .register();
    /**
     * Cast Electric Field, the Trapper's Tripwire: the next three shots close a triangle, and the third ends it. Changes
     * no stat.
     */
    public static final EffectDef ELECTRIC_FIELD = EffectDef.builder("electric_field", Sprites.EFFECTS_TRIPWIRE)
        .rule(new TieShots(TripwireAbility.FIELD_SHOTS, () -> Effects.ELECTRIC_FIELD))
        .sound(Sounds.ABILITY_TRIPWIRE)
        .register();
    /**
     * Dazzled by a Light Beam of an archer with Blinding Light
     * ({@link io.github.asdru22.fridium.combat.upgrades.BlindingLight}), or too heavy for its Closing Net to drag
     * ({@link io.github.asdru22.fridium.combat.upgrades.ClosingNet}): walks 30% slower.
     */
    public static final EffectDef HINDERED = EffectDef.builder("hindered", Sprites.EFFECTS_SLOWED)
        .bonus(Bonus.percent(Stat.MOVE_SPEED, -30))
        .register();

    /**
     * Cast Rain Shots, the Skirmisher's Arrow Rain ({@link io.github.asdru22.fridium.content.abilities.Abilities#RAIN_SHOTS}):
     * each shot drops 15% of the arrows of an Arrow Rain within a tile of where it stops. Changes no stat.
     */
    public static final EffectDef RAIN_SHOTS = EffectDef.builder("rain_shots", Sprites.EFFECTS_STEADY_AIM)
        .rule(new DropArrows(new RainOnShot(0.15, 1, 6)))
        .sound(Sounds.ABILITY_STRENGTH)
        .register();
    /**
     * Arrows of an archer with Pincushion ({@link io.github.asdru22.fridium.combat.upgrades.Pincushion}) are stuck in it: as
     * many as its power says, of the archer who has the most in it. Changes no stat.
     */
    public static final EffectDef PINCUSHION = EffectDef.builder("pincushion", Sprites.EFFECTS_RETALIATION)
        .counted()
        .register();
    /**
     * Just landed from a Grappling Hook of an archer with Flying Start
     * ({@link io.github.asdru22.fridium.combat.upgrades.FlyingStart}): attacks 30% faster.
     */
    public static final EffectDef FLYING_START = EffectDef.builder("flying_start", Sprites.EFFECTS_SWIFT)
        .bonus(Bonus.percent(Stat.ATTACK_SPEED, 30))
        .register();
    /**
     * Hits of an archer with Quick Reload ({@link io.github.asdru22.fridium.combat.perks.QuickReload}) made its next Light
     * Beam cheaper: by as many steps as its power says. Changes no stat.
     */
    public static final EffectDef QUICK_RELOAD = EffectDef.builder("quick_reload", Sprites.EFFECTS_SPELLBLADE)
        .counted()
        .register();

    /**
     * Near a Heavy Arrow ({@link io.github.asdru22.fridium.content.totems.Totems#HEAVY_ARROW}): takes 15% more damage.
     * Renewed while near, gone shortly after.
     */
    public static final EffectDef EXPOSED = EffectDef.builder("exposed", Sprites.EFFECTS_MARKED)
        .bonus(Bonus.flat(Stat.DAMAGE_TAKEN, 15))
        .renewed()
        .register();
    /**
     * Charging a Light Beam ({@link io.github.asdru22.fridium.content.abilities.ChargedShotAbility}) or holding an endless
     * one: walks 40% slower and faces where it aims. Renewed all the time.
     */
    public static final EffectDef CHARGING = EffectDef.builder("charging", Sprites.EFFECTS_STEADY_AIM)
        .bonus(Bonus.percent(Stat.MOVE_SPEED, -40))
        .rule(new FaceAim())
        .renewed()
        .register();

    private Effects() {
    }

    /**
     * The effect with {@code id}, for the network, where an id is all there is; code names effects by constant.
     *
     * @throws IllegalArgumentException for an unknown id
     */
    public static EffectDef get(String id) {
        return REGISTRY.get(id);
    }

    public static Collection<EffectDef> all() {
        return REGISTRY.all();
    }
}
