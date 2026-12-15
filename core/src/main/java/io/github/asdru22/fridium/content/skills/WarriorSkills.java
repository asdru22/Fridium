package io.github.asdru22.fridium.content.skills;

import io.github.asdru22.fridium.abilities.Abilities;
import io.github.asdru22.fridium.net.HeroClass;

/**
 * The warrior's skills and the {@link #TREE} they form.
 */
public final class WarriorSkills {
    public static final SkillNode DASH = SkillNode.ability("dash",
        "Dashes toward the cursor, hurting everything on the way.", 2, "RRR", Abilities.DASH, CommonSkills.DAMAGE);

    public static final SkillTree TREE = SkillTree.of(HeroClass.WARRIOR, CommonSkills.DAMAGE, DASH);

    private WarriorSkills() {
    }
}
