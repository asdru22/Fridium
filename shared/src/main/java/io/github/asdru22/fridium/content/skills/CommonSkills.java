package io.github.asdru22.fridium.content.skills;

import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.stats.StatNode;

/**
 * Skills shared between hero trees, one instance each. The paladin's and the archer's trees use none: their
 * roots are abilities.
 */
public final class CommonSkills {
    /**
     * The root of the mage's and rouge's trees: abilities are unlocked below it. A share, as a
     * fixed amount would mean most to quick, weak weapons and next to nothing deep in a run.
     */
    public static final SkillNode DAMAGE = SkillNode.of("damage-1", 1, s -> StatNode.percent(Stat.DAMAGE, 10, s));

    private CommonSkills() {
    }
}
