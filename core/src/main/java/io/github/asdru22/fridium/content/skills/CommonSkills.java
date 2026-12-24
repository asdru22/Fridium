package io.github.asdru22.fridium.content.skills;

import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.stats.StatNode;

/**
 * Skills shared between hero trees, one instance each. The paladin's tree uses none: its root is an ability.
 */
public final class CommonSkills {
    /**
     * The root of the archer's, mage's and rouge's trees: abilities are unlocked below it.
     */
    public static final SkillNode DAMAGE = SkillNode.of("damage-1", 1, s -> StatNode.flat(Stat.DAMAGE, 1, s));

    private CommonSkills() {
    }
}
