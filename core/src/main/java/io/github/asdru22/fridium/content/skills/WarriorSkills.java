package io.github.asdru22.fridium.content.skills;

import io.github.asdru22.fridium.content.abilities.Abilities;
import io.github.asdru22.fridium.net.HeroClass;

/**
 * The warrior's skills and the {@link #TREE} they form.
 */
public final class WarriorSkills {
    public static final SkillNode DASH = SkillNode.ability("dash", 2, "RRR", Abilities.DASH, CommonSkills.DAMAGE);
    /**
     * Spike and sentry totem share a combo, so the warrior picks one ({@link SkillTree#rivals}); either leads to
     * {@link #HEALING_TOTEM}.
     */
    public static final SkillNode SPIKE_TOTEM = SkillNode.ability("spike-totem", 2, "RRL", Abilities.SPIKE_TOTEM,
        CommonSkills.DAMAGE);
    public static final SkillNode SENTRY_TOTEM = SkillNode.ability("sentry-totem", 2, "RRL", Abilities.SENTRY_TOTEM,
        CommonSkills.DAMAGE);
    public static final SkillNode HEALING_TOTEM = SkillNode.ability("healing-totem", 2, "RLL", Abilities.HEALING_TOTEM,
        Need.any(SPIKE_TOTEM, SENTRY_TOTEM));
    public static final SkillNode STRENGTH = SkillNode.ability("strength", 2, "RLR", Abilities.STRENGTH,
        CommonSkills.DAMAGE);

    public static final SkillTree TREE = SkillTree.of(HeroClass.WARRIOR, CommonSkills.DAMAGE, DASH, SPIKE_TOTEM,
        SENTRY_TOTEM, HEALING_TOTEM, STRENGTH);

    private WarriorSkills() {
    }
}
