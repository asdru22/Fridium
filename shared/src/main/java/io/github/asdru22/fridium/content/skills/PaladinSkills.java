package io.github.asdru22.fridium.content.skills;

import io.github.asdru22.fridium.combat.HitArea;
import io.github.asdru22.fridium.combat.perks.Thorns;
import io.github.asdru22.fridium.combat.totems.ShieldAllies;
import io.github.asdru22.fridium.combat.upgrades.Avenger;
import io.github.asdru22.fridium.combat.upgrades.Bastion;
import io.github.asdru22.fridium.combat.upgrades.Bodyguard;
import io.github.asdru22.fridium.combat.upgrades.ChainIntercept;
import io.github.asdru22.fridium.combat.upgrades.Challenge;
import io.github.asdru22.fridium.combat.upgrades.DomeRush;
import io.github.asdru22.fridium.combat.upgrades.Execute;
import io.github.asdru22.fridium.combat.upgrades.FallenStar;
import io.github.asdru22.fridium.combat.upgrades.LastLight;
import io.github.asdru22.fridium.combat.upgrades.Overflow;
import io.github.asdru22.fridium.combat.upgrades.PassingJudgement;
import io.github.asdru22.fridium.combat.upgrades.Riposte;
import io.github.asdru22.fridium.combat.upgrades.Sanctuary;
import io.github.asdru22.fridium.combat.upgrades.ShakenFaith;
import io.github.asdru22.fridium.combat.upgrades.SharedVigil;
import io.github.asdru22.fridium.combat.upgrades.SpikedShield;
import io.github.asdru22.fridium.combat.upgrades.Spite;
import io.github.asdru22.fridium.content.abilities.Abilities;
import io.github.asdru22.fridium.content.abilities.LeapAbility;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.physics.ReachShape.Sphere;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.stats.StatNode;

/**
 * The paladin's skills and the {@link #TREE} they form ({@code docs/plan.md}): its spine, the four abilities and the
 * shared stats between them, and the three archetypes beside it, {@link #VANGUARD}, {@link #WARDEN} and
 * {@link #BULWARK}. Its root is {@link #DASH}.
 */
public final class PaladinSkills {
    /**
     * Leaps at whoever threatens it or an ally, and punishes them.
     */
    public static final Archetype VANGUARD = new Archetype("vanguard", Archetype.Role.DAMAGE);

    /**
     * Heals and protects the party through its totem.
     */
    public static final Archetype WARDEN = new Archetype("warden", Archetype.Role.SUPPORT);

    /**
     * Draws foes and holds against them behind its shield.
     */
    public static final Archetype BULWARK = new Archetype("bulwark", Archetype.Role.TANK);

    public static final SkillNode DASH = SkillNode.builder("dash", SkillKind.ABILITY).at(4, 0)
        .casts("RRR", Abilities.DASH).build();
    public static final SkillNode TOUGHNESS = SkillNode.builder("toughness", SkillKind.STAT).at(4, 1).below(DASH)
        .stats(s -> StatNode.flat(Stat.MAX_HEALTH, 15, s)).build();
    public static final SkillNode SHIELD_TOTEM = SkillNode.builder("shield-totem", SkillKind.ABILITY).at(3, 2)
        .below(TOUGHNESS).casts("RRL", Abilities.SHIELD_TOTEM).build();
    public static final SkillNode DEEP_RESERVES = SkillNode.builder("deep-reserves", SkillKind.STAT).at(4, 5)
        .below(TOUGHNESS).stats(s -> StatNode.flat(Stat.MAX_MANA, 20, s)).build();
    public static final SkillNode BRACE = SkillNode.builder("brace", SkillKind.ABILITY).at(3, 6)
        .below(DEEP_RESERVES).casts("RLR", Abilities.BRACE).build();
    public static final SkillNode DRILL = SkillNode.builder("drill", SkillKind.STAT).at(4, 8).below(DEEP_RESERVES)
        .stats(s -> StatNode.flat(Stat.ATTACK_SPEED, 0.2, s)).build();
    public static final SkillNode JUDGEMENT = SkillNode.builder("judgement", SkillKind.ABILITY).at(3, 9).below(DRILL)
        .casts("RLL", Abilities.JUDGEMENT).build();

    public static final SkillNode SHARP_EDGE = SkillNode.builder("sharp-edge", SkillKind.STAT).in(VANGUARD).at(1, 1)
        .below(DASH).stats(s -> StatNode.percent(Stat.DAMAGE, 15, s)).build();
    public static final SkillNode LIGHT_STEP = SkillNode.builder("light-step", SkillKind.UPGRADE).in(VANGUARD)
        .at(1, 2).below(SHARP_EDGE).touches(DASH).stats(s -> StatNode.flat(Stat.DASH_MANA_CUT, 8, s)).build();
    public static final SkillNode MOMENTUM = SkillNode.builder("momentum", SkillKind.POWER).in(VANGUARD)
        .at(1, 3).below(LIGHT_STEP).touches(DASH).stats(s -> StatNode.flat(Stat.DASH_POWER, 20, s)).build();
    public static final SkillNode DOME_RUSH = SkillNode.builder("dome-rush", SkillKind.UPGRADE).in(VANGUARD)
        .at(2, 3).below(LIGHT_STEP).touches(SHIELD_TOTEM).upgrades(new DomeRush(0.5)).build();
    public static final SkillNode INTERCEPT = SkillNode.builder("intercept", SkillKind.CHANGE).in(VANGUARD)
        .at(1, 4).below(MOMENTUM).changes(DASH, Abilities.INTERCEPT).build();
    public static final SkillNode BODYGUARD = SkillNode.builder("bodyguard", SkillKind.VERSION).in(VANGUARD)
        .at(2, 5).below(INTERCEPT).touches(DASH).upgrades(new Bodyguard(3)).build();
    public static final SkillNode CHAIN_INTERCEPT = SkillNode.builder("chain-intercept", SkillKind.MILESTONE)
        .in(VANGUARD).at(1, 6).below(INTERCEPT).touches(DASH).upgrades(new ChainIntercept(2)).build();
    public static final SkillNode RIPOSTE = SkillNode.builder("riposte", SkillKind.UPGRADE).in(VANGUARD)
        .at(0, 7).below(MOMENTUM).touches(BRACE).upgrades(new Riposte(5, 5)).build();
    public static final SkillNode AVENGER = SkillNode.builder("avenger", SkillKind.VERSION).in(VANGUARD)
        .at(1, 8).below(CHAIN_INTERCEPT).touches(DASH).upgrades(new Avenger(0.5, 3)).build();
    public static final SkillNode EXECUTE = SkillNode.builder("execute", SkillKind.UPGRADE).in(VANGUARD)
        .at(2, 10).below(AVENGER).touches(JUDGEMENT).upgrades(new Execute(2)).build();
    public static final SkillNode FALLEN_STAR = SkillNode.builder("fallen-star", SkillKind.FINAL_FORM).in(VANGUARD)
        .at(1, 11).below(AVENGER).touches(DASH)
        .upgrades(new FallenStar(new LeapAbility.Impact(25, HitArea.blow(new Sphere(3))), 2)).build();

    public static final SkillNode DEVOTION = SkillNode.builder("devotion", SkillKind.STAT).in(WARDEN).at(6, 2)
        .below(TOUGHNESS).stats(s -> StatNode.flat(Stat.MANA_REGEN, 1, s)).build();
    public static final SkillNode LASTING_TOTEM = SkillNode.builder("lasting-totem", SkillKind.UPGRADE).in(WARDEN)
        .at(6, 3).below(DEVOTION).touches(SHIELD_TOTEM).stats(s -> StatNode.flat(Stat.TOTEM_SECONDS, 4, s)).build();
    public static final SkillNode STURDY_TOTEM = SkillNode.builder("sturdy-totem", SkillKind.UPGRADE).in(WARDEN)
        .at(5, 4).below(LASTING_TOTEM).touches(SHIELD_TOTEM).stats(s -> StatNode.flat(Stat.TOTEM_HEALTH, 50, s)).build();
    public static final SkillNode TOTEM_POWER = SkillNode.builder("totem-power", SkillKind.POWER).in(WARDEN)
        .at(6, 4).below(LASTING_TOTEM).touches(SHIELD_TOTEM).stats(s -> StatNode.flat(Stat.TOTEM_POWER, 20, s)).build();
    public static final SkillNode MENDING_TOTEM = SkillNode.builder("mending-totem", SkillKind.CHANGE).in(WARDEN)
        .at(6, 5).below(TOTEM_POWER).changes(SHIELD_TOTEM, Abilities.MENDING_TOTEM).build();
    public static final SkillNode TWIN_DOMES = SkillNode.builder("twin-domes", SkillKind.MILESTONE).in(WARDEN)
        .at(6, 6).below(MENDING_TOTEM).touches(SHIELD_TOTEM).stats(s -> StatNode.flat(Stat.TOTEM_COUNT, 1, s)).build();
    public static final SkillNode OVERFLOW = SkillNode.builder("overflow", SkillKind.VERSION).in(WARDEN)
        .at(6, 7).below(TWIN_DOMES).touches(SHIELD_TOTEM).upgrades(new Overflow(0.1, 5)).build();
    public static final SkillNode SHARED_VIGIL = SkillNode.builder("shared-vigil", SkillKind.UPGRADE).in(WARDEN)
        .at(5, 7).below(STURDY_TOTEM).touches(BRACE).upgrades(new SharedVigil(new Sphere(3))).build();
    public static final SkillNode LAST_LIGHT = SkillNode.builder("last-light", SkillKind.VERSION).in(WARDEN)
        .at(5, 9).below(OVERFLOW).touches(SHIELD_TOTEM).upgrades(new LastLight(0.4, 2)).build();
    public static final SkillNode PASSING_JUDGEMENT = SkillNode.builder("passing-judgement", SkillKind.UPGRADE)
        .in(WARDEN).at(3, 10).below(STURDY_TOTEM).touches(JUDGEMENT).upgrades(new PassingJudgement(new Sphere(6))).build();
    /**
     * Its shield outlasts the Mending Totem's period a little, so it holds while an ally stays inside.
     */
    public static final SkillNode SANCTUARY = SkillNode.builder("sanctuary", SkillKind.FINAL_FORM).in(WARDEN)
        .at(4, 11).below(OVERFLOW).touches(SHIELD_TOTEM)
        .upgrades(new Sanctuary(new ShieldAllies(Effects.SHIELDED, 1.5f))).build();

    public static final SkillNode PLATING = SkillNode.builder("plating", SkillKind.STAT).in(BULWARK).at(8, 1)
        .below(TOUGHNESS).stats(s -> StatNode.flat(Stat.DEFENSE, 5, s)).build();
    public static final SkillNode QUICK_PLANTING = SkillNode.builder("quick-planting", SkillKind.UPGRADE).in(BULWARK)
        .at(9, 3).below(PLATING).touches(SHIELD_TOTEM).stats(s -> StatNode.flat(Stat.TOTEM_MANA_CUT, 10, s)).build();
    public static final SkillNode TAUNT_TOTEM = SkillNode.builder("taunt-totem", SkillKind.CHANGE).in(BULWARK)
        .at(7, 5).below(PLATING).changes(SHIELD_TOTEM, Abilities.TAUNT_TOTEM).build();
    public static final SkillNode SPITE = SkillNode.builder("spite", SkillKind.VERSION).in(BULWARK)
        .at(7, 6).below(TAUNT_TOTEM).touches(SHIELD_TOTEM).upgrades(new Spite(new Thorns(5))).build();
    public static final SkillNode LONG_STAND = SkillNode.builder("long-stand", SkillKind.UPGRADE).in(BULWARK)
        .at(8, 6).below(PLATING).touches(BRACE).stats(s -> StatNode.flat(Stat.BRACE_SECONDS, 2, s)).build();
    public static final SkillNode IRON_WILL = SkillNode.builder("iron-will", SkillKind.POWER).in(BULWARK)
        .at(8, 7).below(LONG_STAND).touches(BRACE).stats(s -> StatNode.flat(Stat.BRACE_POWER, 20, s)).build();
    public static final SkillNode GUARD = SkillNode.builder("guard", SkillKind.CHANGE).in(BULWARK)
        .at(8, 8).below(IRON_WILL).changes(BRACE, Abilities.GUARD).build();
    public static final SkillNode CHALLENGE = SkillNode.builder("challenge", SkillKind.MILESTONE).in(BULWARK)
        .at(8, 9).below(GUARD).touches(BRACE).upgrades(new Challenge(new Sphere(4), 4, 0.3f, 3)).build();
    public static final SkillNode SHAKEN_FAITH = SkillNode.builder("shaken-faith", SkillKind.UPGRADE).in(BULWARK)
        .at(9, 10).below(IRON_WILL).touches(JUDGEMENT).upgrades(new ShakenFaith()).build();
    public static final SkillNode SPIKED_SHIELD = SkillNode.builder("spiked-shield", SkillKind.VERSION).in(BULWARK)
        .at(8, 10).below(CHALLENGE).touches(BRACE).upgrades(new SpikedShield(new Thorns(4))).build();
    public static final SkillNode BASTION = SkillNode.builder("bastion", SkillKind.FINAL_FORM).in(BULWARK)
        .at(8, 11).below(SPIKED_SHIELD).touches(BRACE).upgrades(new Bastion(new Sphere(3), 0.5, 60, HitArea.blow(new Sphere(3)))).build();

    public static final SkillTree TREE = SkillTree.of(HeroClass.PALADIN, DASH, TOUGHNESS, SHIELD_TOTEM, DEEP_RESERVES,
        BRACE, DRILL, JUDGEMENT,
        SHARP_EDGE, LIGHT_STEP, MOMENTUM, DOME_RUSH, INTERCEPT, BODYGUARD, CHAIN_INTERCEPT, RIPOSTE, AVENGER, EXECUTE,
        FALLEN_STAR,
        DEVOTION, LASTING_TOTEM, STURDY_TOTEM, TOTEM_POWER, MENDING_TOTEM, TWIN_DOMES, OVERFLOW, SHARED_VIGIL, LAST_LIGHT,
        PASSING_JUDGEMENT, SANCTUARY,
        PLATING, QUICK_PLANTING, TAUNT_TOTEM, SPITE, LONG_STAND, IRON_WILL, GUARD, CHALLENGE, SHAKEN_FAITH, SPIKED_SHIELD,
        BASTION);

    private PaladinSkills() {
    }
}
