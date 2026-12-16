package io.github.asdru22.fridium.content.skills;

import io.github.asdru22.fridium.abilities.Abilities;
import io.github.asdru22.fridium.net.HeroClass;

/**
 * The warrior's skills and the {@link #TREE} they form.
 */
public final class WarriorSkills {
    public static final SkillNode DASH = SkillNode.ability("dash",
        "Dashes toward the cursor, hurting everything on the way.", 2, "RRR", Abilities.DASH, CommonSkills.DAMAGE);
    /**
     * Spike and sentry totem share a combo, so the warrior picks one ({@link SkillTree#rivals}); either leads to
     * {@link #HEALING_TOTEM}.
     */
    public static final SkillNode SPIKE_TOTEM = SkillNode.ability("spike-totem",
        "Plants a totem at your feet that hurts enemies around it.", 2, "RRL", Abilities.SPIKE_TOTEM,
        CommonSkills.DAMAGE);
    public static final SkillNode SENTRY_TOTEM = SkillNode.ability("sentry-totem",
        "Plants a totem at your feet that shoots the nearest enemy.", 2, "RRL", Abilities.SENTRY_TOTEM,
        CommonSkills.DAMAGE);
    public static final SkillNode HEALING_TOTEM = SkillNode.ability("healing-totem",
        "Plants a totem at your feet that heals allies around it.", 2, "RLL", Abilities.HEALING_TOTEM,
        Need.any(SPIKE_TOTEM, SENTRY_TOTEM));
    public static final SkillNode STRENGTH = SkillNode.ability("strength",
        "Raises your damage for a while.", 2, "RLR", Abilities.STRENGTH,
        CommonSkills.DAMAGE);

    public static final SkillTree TREE = SkillTree.of(HeroClass.WARRIOR, CommonSkills.DAMAGE, DASH, SPIKE_TOTEM,
        SENTRY_TOTEM, HEALING_TOTEM, STRENGTH);

    private WarriorSkills() {
    }
}
