package io.github.asdru22.fridium.content.skills;

import io.github.asdru22.fridium.combat.totems.ShieldAllies;
import io.github.asdru22.fridium.combat.upgrades.LastLight;
import io.github.asdru22.fridium.combat.upgrades.Overflow;
import io.github.asdru22.fridium.combat.upgrades.PassingJudgement;
import io.github.asdru22.fridium.combat.upgrades.Sanctuary;
import io.github.asdru22.fridium.combat.upgrades.SharedVigil;
import io.github.asdru22.fridium.content.abilities.Abilities;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.stats.StatNode;

/**
 * The paladin's skills and the {@link #TREE} they form ({@code docs/plan.md}): its spine, the four abilities and the
 * shared stats between them, and for now one archetype beside it, {@link #WARDEN}. Its root is {@link #DASH}.
 */
public final class PaladinSkills {
    /**
     * Heals and protects the party through its totem.
     */
    public static final Archetype WARDEN = new Archetype("warden", Archetype.Role.SUPPORT);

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
        .at(5, 7).below(STURDY_TOTEM).touches(BRACE).upgrades(new SharedVigil(3)).build();
    public static final SkillNode LAST_LIGHT = SkillNode.builder("last-light", SkillKind.VERSION).in(WARDEN)
        .at(5, 9).below(OVERFLOW).touches(SHIELD_TOTEM).upgrades(new LastLight(0.4, 2)).build();
    public static final SkillNode PASSING_JUDGEMENT = SkillNode.builder("passing-judgement", SkillKind.UPGRADE)
        .in(WARDEN).at(3, 10).below(STURDY_TOTEM).touches(JUDGEMENT).upgrades(new PassingJudgement(6)).build();
    /**
     * Its shield outlasts the Mending Totem's period a little, so it holds while an ally stays inside.
     */
    public static final SkillNode SANCTUARY = SkillNode.builder("sanctuary", SkillKind.FINAL_FORM).in(WARDEN)
        .at(4, 11).below(OVERFLOW).touches(SHIELD_TOTEM)
        .upgrades(new Sanctuary(new ShieldAllies(Effects.SHIELDED, 1.5f))).build();

    public static final SkillTree TREE = SkillTree.of(HeroClass.PALADIN, DASH, TOUGHNESS, SHIELD_TOTEM, DEEP_RESERVES,
        BRACE, DRILL, JUDGEMENT,
        DEVOTION, LASTING_TOTEM, STURDY_TOTEM, TOTEM_POWER, MENDING_TOTEM, TWIN_DOMES, OVERFLOW, SHARED_VIGIL, LAST_LIGHT,
        PASSING_JUDGEMENT, SANCTUARY);

    private PaladinSkills() {
    }
}
