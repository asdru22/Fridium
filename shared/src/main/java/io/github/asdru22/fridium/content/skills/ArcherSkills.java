package io.github.asdru22.fridium.content.skills;

import io.github.asdru22.fridium.combat.perks.QuickReload;
import io.github.asdru22.fridium.combat.upgrades.Accelerator;
import io.github.asdru22.fridium.combat.upgrades.Ambush;
import io.github.asdru22.fridium.combat.upgrades.BlindingLight;
import io.github.asdru22.fridium.combat.upgrades.BurnThrough;
import io.github.asdru22.fridium.combat.upgrades.ClosingNet;
import io.github.asdru22.fridium.combat.upgrades.DeepImpact;
import io.github.asdru22.fridium.combat.upgrades.Detonation;
import io.github.asdru22.fridium.combat.upgrades.EndlessRain;
import io.github.asdru22.fridium.combat.upgrades.EternalLight;
import io.github.asdru22.fridium.combat.upgrades.FeedingCurrent;
import io.github.asdru22.fridium.combat.upgrades.FirstShock;
import io.github.asdru22.fridium.combat.upgrades.HighGround;
import io.github.asdru22.fridium.combat.upgrades.Overcharge;
import io.github.asdru22.fridium.combat.upgrades.Overload;
import io.github.asdru22.fridium.combat.upgrades.PartingShots;
import io.github.asdru22.fridium.combat.upgrades.Pincushion;
import io.github.asdru22.fridium.combat.upgrades.Recall;
import io.github.asdru22.fridium.combat.upgrades.Retrieval;
import io.github.asdru22.fridium.combat.upgrades.Shrapnel;
import io.github.asdru22.fridium.combat.upgrades.SureFooting;
import io.github.asdru22.fridium.combat.upgrades.ThornyGround;
import io.github.asdru22.fridium.content.abilities.Abilities;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.stats.StatNode;

/**
 * The archer's skills and the {@link #TREE} they form ({@code docs/plan-archer.md}): its spine, the four abilities and the
 * shared stats between them, and the three archetypes beside it, {@link #TRAPPER}, {@link #SKIRMISHER} and
 * {@link #DEADEYE}.
 * Its root is {@link #ARROW_RAIN}.
 */
public final class ArcherSkills {
    /**
     * Hurts foes over an area with what it leaves on the ground.
     */
    public static final Archetype TRAPPER = new Archetype("trapper", Archetype.Role.DAMAGE);
    /**
     * Hurts foes with as many arrows as it can shoot and drop.
     */
    public static final Archetype SKIRMISHER = new Archetype("skirmisher", Archetype.Role.DAMAGE);
    /**
     * Hurts one foe, or a line of them, with few heavy shots.
     */
    public static final Archetype DEADEYE = new Archetype("deadeye", Archetype.Role.DAMAGE);

    public static final SkillNode ARROW_RAIN = SkillNode.builder("arrow-rain", SkillKind.ABILITY).at(4, 0)
        .casts("RRL", Abilities.ARROW_RAIN).build();
    public static final SkillNode LIGHT_FEET = SkillNode.builder("light-feet", SkillKind.STAT).at(4, 1)
        .below(ARROW_RAIN).stats(s -> StatNode.flat(Stat.MOVE_SPEED, 0.3, s)).build();
    public static final SkillNode TRIPWIRE = SkillNode.builder("tripwire", SkillKind.ABILITY).at(3, 2)
        .below(LIGHT_FEET).casts("RLR", Abilities.TRIPWIRE).build();
    public static final SkillNode DEEP_FOCUS = SkillNode.builder("deep-focus", SkillKind.STAT).at(4, 3)
        .below(LIGHT_FEET).stats(s -> StatNode.flat(Stat.MAX_MANA, 20, s)).build();
    public static final SkillNode GRAPPLING_HOOK = SkillNode.builder("grappling-hook", SkillKind.ABILITY).at(3, 4)
        .below(DEEP_FOCUS).casts("RRR", Abilities.GRAPPLING_HOOK).build();
    public static final SkillNode KEEN_EYE = SkillNode.builder("keen-eye", SkillKind.STAT).at(4, 5)
        .below(DEEP_FOCUS).stats(s -> StatNode.flat(Stat.CRIT_CHANCE, 0.05, s)).build();
    public static final SkillNode LIGHT_BEAM = SkillNode.builder("light-beam", SkillKind.ABILITY).at(3, 6)
        .below(KEEN_EYE).casts("RLL", Abilities.LIGHT_BEAM).build();

    public static final SkillNode PREPARATION = SkillNode.builder("preparation", SkillKind.STAT).in(TRAPPER)
        .at(1, 1).below(ARROW_RAIN).stats(s -> StatNode.flat(Stat.COOLDOWN_REDUCTION, 10, s)).build();
    public static final SkillNode LONG_WIRE = SkillNode.builder("long-wire", SkillKind.UPGRADE).in(TRAPPER)
        .at(1, 2).below(PREPARATION).touches(TRIPWIRE)
        .stats(s -> StatNode.flat(Stat.TRIPWIRE_LENGTH, 3, s)).build();
    public static final SkillNode LASTING_CHARGE = SkillNode.builder("lasting-charge", SkillKind.UPGRADE).in(TRAPPER)
        .at(0, 3).below(LONG_WIRE).touches(TRIPWIRE)
        .stats(s -> StatNode.flat(Stat.TRIPWIRE_SECONDS, 3, s)).build();
    public static final SkillNode THORNY_GROUND = SkillNode.builder("thorny-ground", SkillKind.UPGRADE).in(TRAPPER)
        .at(2, 3).below(LONG_WIRE).touches(ARROW_RAIN).upgrades(new ThornyGround(4, 0.5f, 4)).build();
    public static final SkillNode HIGH_VOLTAGE = SkillNode.builder("high-voltage", SkillKind.POWER).in(TRAPPER)
        .at(1, 4).below(LONG_WIRE).touches(TRIPWIRE)
        .stats(s -> StatNode.flat(Stat.TRIPWIRE_POWER, 20, s)).build();
    public static final SkillNode AMBUSH = SkillNode.builder("ambush", SkillKind.UPGRADE).in(TRAPPER)
        .at(0, 5).below(HIGH_VOLTAGE).touches(GRAPPLING_HOOK).upgrades(new Ambush(1, 1.5f, 6)).build();
    public static final SkillNode ELECTRIC_FIELD = SkillNode.builder("electric-field", SkillKind.CHANGE).in(TRAPPER)
        .at(1, 5).below(HIGH_VOLTAGE).changes(TRIPWIRE, Abilities.ELECTRIC_FIELD).build();
    public static final SkillNode BLINDING_LIGHT = SkillNode.builder("blinding-light", SkillKind.UPGRADE).in(TRAPPER)
        .at(2, 6).below(HIGH_VOLTAGE).touches(LIGHT_BEAM).upgrades(new BlindingLight(2)).build();
    public static final SkillNode CLOSING_NET = SkillNode.builder("closing-net", SkillKind.MILESTONE).in(TRAPPER)
        .at(1, 7).below(ELECTRIC_FIELD).touches(TRIPWIRE).upgrades(new ClosingNet(0.4f, 1.5f)).build();
    public static final SkillNode FEEDING_CURRENT = SkillNode.builder("feeding-current", SkillKind.VERSION).in(TRAPPER)
        .at(1, 9).below(CLOSING_NET).touches(TRIPWIRE).upgrades(new FeedingCurrent(0.5f, 3)).build();
    public static final SkillNode STORM_CRAFT = SkillNode.builder("storm-craft", SkillKind.STAT).in(TRAPPER)
        .at(1, 10).below(FEEDING_CURRENT).stats(s -> StatNode.percent(Stat.ABILITY_DAMAGE, 10, s)).build();
    public static final SkillNode OVERLOAD = SkillNode.builder("overload", SkillKind.VERSION).in(TRAPPER)
        .at(1, 11).below(STORM_CRAFT).touches(TRIPWIRE).upgrades(new Overload(0.5)).build();
    public static final SkillNode DETONATION = SkillNode.builder("detonation", SkillKind.FINAL_FORM).in(TRAPPER)
        .at(1, 13).below(OVERLOAD).touches(TRIPWIRE).upgrades(new Detonation(30, 0.2, 5, 1.5f)).build();

    public static final SkillNode QUICK_FINGERS = SkillNode.builder("quick-fingers", SkillKind.STAT).in(SKIRMISHER)
        .at(6, 2).below(LIGHT_FEET).stats(s -> StatNode.flat(Stat.ATTACK_SPEED, 0.2, s)).build();
    public static final SkillNode ACCELERATOR = SkillNode.builder("accelerator", SkillKind.UPGRADE).in(SKIRMISHER)
        .at(5, 3).below(QUICK_FINGERS).touches(TRIPWIRE).upgrades(new Accelerator(0.4, 0.2)).build();
    public static final SkillNode FULL_QUIVER = SkillNode.builder("full-quiver", SkillKind.UPGRADE).in(SKIRMISHER)
        .at(6, 3).below(QUICK_FINGERS).touches(ARROW_RAIN)
        .stats(s -> StatNode.flat(Stat.ARROW_RAIN_ARROWS, 5, s)).build();
    public static final SkillNode SHARP_RAIN = SkillNode.builder("sharp-rain", SkillKind.POWER).in(SKIRMISHER)
        .at(6, 4).below(FULL_QUIVER).touches(ARROW_RAIN)
        .stats(s -> StatNode.flat(Stat.ARROW_RAIN_POWER, 20, s)).build();
    public static final SkillNode PARTING_SHOTS = SkillNode.builder("parting-shots", SkillKind.UPGRADE).in(SKIRMISHER)
        .at(5, 5).below(SHARP_RAIN).touches(GRAPPLING_HOOK).upgrades(new PartingShots(4, 6, 7)).build();
    public static final SkillNode RAIN_SHOTS = SkillNode.builder("rain-shots", SkillKind.CHANGE).in(SKIRMISHER)
        .at(6, 5).below(SHARP_RAIN).changes(ARROW_RAIN, Abilities.RAIN_SHOTS).build();
    public static final SkillNode PINCUSHION = SkillNode.builder("pincushion", SkillKind.MILESTONE).in(SKIRMISHER)
        .at(6, 7).below(RAIN_SHOTS).touches(ARROW_RAIN).upgrades(new Pincushion(8, 40)).build();
    /**
     * The same object hears of the hits and of the casts.
     */
    private static final QuickReload RELOAD = new QuickReload(0.1, 5);
    public static final SkillNode QUICK_RELOAD = SkillNode.builder("quick-reload", SkillKind.UPGRADE).in(SKIRMISHER)
        .at(4, 8).below(SHARP_RAIN).touches(LIGHT_BEAM).upgrades(RELOAD).perks(RELOAD).build();
    public static final SkillNode RETRIEVAL = SkillNode.builder("retrieval", SkillKind.VERSION).in(SKIRMISHER)
        .at(6, 8).below(PINCUSHION).touches(ARROW_RAIN).upgrades(new Retrieval(1)).build();
    public static final SkillNode SHRAPNEL = SkillNode.builder("shrapnel", SkillKind.VERSION).in(SKIRMISHER)
        .at(5, 9).below(RETRIEVAL).touches(ARROW_RAIN).upgrades(new Shrapnel(20, 1.5f)).build();
    public static final SkillNode BARBED_TIPS = SkillNode.builder("barbed-tips", SkillKind.STAT).in(SKIRMISHER)
        .at(6, 10).below(RETRIEVAL).stats(s -> StatNode.flat(Stat.CRIT_MULTIPLIER, 0.25, s)).build();
    public static final SkillNode ENDLESS_RAIN = SkillNode.builder("endless-rain", SkillKind.VERSION).in(SKIRMISHER)
        .at(6, 11).below(BARBED_TIPS).touches(ARROW_RAIN).upgrades(new EndlessRain(0.5f, 3)).build();
    public static final SkillNode RECALL = SkillNode.builder("recall", SkillKind.FINAL_FORM).in(SKIRMISHER)
        .at(4, 13).below(ENDLESS_RAIN).touches(ARROW_RAIN).upgrades(new Recall(8, 18)).build();

    public static final SkillNode STEADY_HAND = SkillNode.builder("steady-hand", SkillKind.STAT).in(DEADEYE)
        .at(8, 1).below(LIGHT_FEET).stats(s -> StatNode.percent(Stat.ABILITY_DAMAGE, 10, s)).build();
    public static final SkillNode DEEP_IMPACT = SkillNode.builder("deep-impact", SkillKind.UPGRADE).in(DEADEYE)
        .at(7, 3).below(STEADY_HAND).touches(ARROW_RAIN).upgrades(new DeepImpact(2)).build();
    public static final SkillNode FIRST_SHOCK = SkillNode.builder("first-shock", SkillKind.UPGRADE).in(DEADEYE)
        .at(9, 3).below(STEADY_HAND).touches(TRIPWIRE).upgrades(new FirstShock(2)).build();
    public static final SkillNode HEAVY_ARROW = SkillNode.builder("heavy-arrow", SkillKind.CHANGE).in(DEADEYE)
        .at(7, 5).below(STEADY_HAND).changes(ARROW_RAIN, Abilities.HEAVY_ARROW).build();
    public static final SkillNode HIGH_GROUND = SkillNode.builder("high-ground", SkillKind.UPGRADE).in(DEADEYE)
        .at(9, 5).below(STEADY_HAND).touches(GRAPPLING_HOOK).upgrades(new HighGround(2)).build();
    public static final SkillNode LONG_SIGHT = SkillNode.builder("long-sight", SkillKind.UPGRADE).in(DEADEYE)
        .at(8, 6).below(STEADY_HAND).touches(LIGHT_BEAM)
        .stats(s -> StatNode.flat(Stat.LIGHT_BEAM_RANGE, 5, s)).build();
    public static final SkillNode BEAM_POWER = SkillNode.builder("beam-power", SkillKind.POWER).in(DEADEYE)
        .at(8, 7).below(LONG_SIGHT).touches(LIGHT_BEAM)
        .stats(s -> StatNode.flat(Stat.LIGHT_BEAM_POWER, 20, s)).build();
    public static final SkillNode CHARGED_SHOT = SkillNode.builder("charged-shot", SkillKind.CHANGE).in(DEADEYE)
        .at(8, 8).below(BEAM_POWER).changes(LIGHT_BEAM, Abilities.CHARGED_SHOT).build();
    public static final SkillNode OVERCHARGE = SkillNode.builder("overcharge", SkillKind.MILESTONE).in(DEADEYE)
        .at(8, 9).below(CHARGED_SHOT).touches(LIGHT_BEAM).upgrades(new Overcharge(80, 1.6f, 25)).build();
    public static final SkillNode SURE_FOOTING = SkillNode.builder("sure-footing", SkillKind.VERSION).in(DEADEYE)
        .at(8, 10).below(OVERCHARGE).touches(LIGHT_BEAM).upgrades(new SureFooting(0.5f)).build();
    public static final SkillNode DEEP_BREATH = SkillNode.builder("deep-breath", SkillKind.STAT).in(DEADEYE)
        .at(8, 11).below(SURE_FOOTING).stats(s -> StatNode.flat(Stat.MANA_REGEN, 1, s)).build();
    public static final SkillNode BURN_THROUGH = SkillNode.builder("burn-through", SkillKind.VERSION).in(DEADEYE)
        .at(8, 12).below(DEEP_BREATH).touches(LIGHT_BEAM).upgrades(new BurnThrough(0.5)).build();
    public static final SkillNode ETERNAL_LIGHT = SkillNode.builder("eternal-light", SkillKind.FINAL_FORM).in(DEADEYE)
        .at(8, 13).below(BURN_THROUGH).touches(LIGHT_BEAM)
        .upgrades(new EternalLight(0.15, 0.2f, 15, 90)).build();

    public static final SkillTree TREE = SkillTree.of(HeroClass.ARCHER, ARROW_RAIN, LIGHT_FEET, TRIPWIRE, DEEP_FOCUS,
        GRAPPLING_HOOK, KEEN_EYE, LIGHT_BEAM,
        PREPARATION, LONG_WIRE, LASTING_CHARGE, THORNY_GROUND, HIGH_VOLTAGE, AMBUSH, ELECTRIC_FIELD, BLINDING_LIGHT,
        CLOSING_NET, FEEDING_CURRENT, STORM_CRAFT, OVERLOAD, DETONATION,
        QUICK_FINGERS, ACCELERATOR, FULL_QUIVER, SHARP_RAIN, PARTING_SHOTS, RAIN_SHOTS, PINCUSHION, QUICK_RELOAD,
        RETRIEVAL, SHRAPNEL, BARBED_TIPS, ENDLESS_RAIN, RECALL,
        STEADY_HAND, DEEP_IMPACT, FIRST_SHOCK, HEAVY_ARROW, HIGH_GROUND, LONG_SIGHT, BEAM_POWER, CHARGED_SHOT,
        OVERCHARGE, SURE_FOOTING, DEEP_BREATH, BURN_THROUGH, ETERNAL_LIGHT);

    private ArcherSkills() {
    }
}
