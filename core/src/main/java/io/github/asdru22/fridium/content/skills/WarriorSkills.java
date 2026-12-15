package io.github.asdru22.fridium.content.skills;

import io.github.asdru22.fridium.abilities.Abilities;
import io.github.asdru22.fridium.net.HeroClass;

/**
 * The warrior's skills and the {@link #TREE} they form.
 */
public final class WarriorSkills {
    public static final SkillNode DASH = SkillNode.ability("dash",
        "Dashes toward the cursor, hurting everything on the way.", 2, "RRR", Abilities.DASH, CommonSkills.DAMAGE);
    public static final SkillNode SPIKE_TOTEM = SkillNode.ability("spike-totem",
        "Plants a totem at your feet that hurts enemies around it.", 2, "RRL", Abilities.SPIKE_TOTEM,
        CommonSkills.DAMAGE);
    public static final SkillNode HEALING_TOTEM = SkillNode.ability("healing-totem",
        "Plants a totem at your feet that heals allies around it.", 2, "RLL", Abilities.HEALING_TOTEM, SPIKE_TOTEM);
    public static final SkillNode SUMMON_WOLF = SkillNode.ability("summon-wolf",
        "Summons a wolf that fights by your side until it or you fall.", 2, "RLR", Abilities.SUMMON_WOLF,
        CommonSkills.DAMAGE);

    public static final SkillTree TREE = SkillTree.of(HeroClass.WARRIOR, CommonSkills.DAMAGE, DASH, SPIKE_TOTEM,
        HEALING_TOTEM, SUMMON_WOLF);

    private WarriorSkills() {
    }
}
