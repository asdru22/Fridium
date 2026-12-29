package io.github.asdru22.fridium.content.skills;

import io.github.asdru22.fridium.content.abilities.Abilities;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.stats.StatNode;

/**
 * The archer's skills and the {@link #TREE} they form ({@code docs/plan-archer.md}): so far its spine, the four abilities
 * and the shared stats between them. Its root is {@link #ARROW_RAIN}.
 */
public final class ArcherSkills {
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

    public static final SkillTree TREE = SkillTree.of(HeroClass.ARCHER, ARROW_RAIN, LIGHT_FEET, TRIPWIRE, DEEP_FOCUS,
        GRAPPLING_HOOK, KEEN_EYE, LIGHT_BEAM);

    private ArcherSkills() {
    }
}
