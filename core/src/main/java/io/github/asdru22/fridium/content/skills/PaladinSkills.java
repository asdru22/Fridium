package io.github.asdru22.fridium.content.skills;

import io.github.asdru22.fridium.content.abilities.Abilities;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.stats.StatNode;

/**
 * The paladin's skills and the {@link #TREE} they form: for now only its spine, the four abilities and the shared stats
 * between them ({@code docs/plan.md}). Its root is {@link #DASH}. The archetype regions go in the columns either side.
 */
public final class PaladinSkills {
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

    public static final SkillTree TREE = SkillTree.of(HeroClass.PALADIN, DASH, TOUGHNESS, SHIELD_TOTEM, DEEP_RESERVES,
        BRACE, DRILL, JUDGEMENT);

    private PaladinSkills() {
    }
}
