package io.github.asdru22.fridium.content.skills;

import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.stats.StatNode;

/**
 * Skills every hero's tree starts from. One instance each, shared by those trees.
 */
public final class CommonSkills {
    /**
     * The root of every tree: abilities are unlocked below it.
     */
    public static final SkillNode DAMAGE = SkillNode.of("damage-1", "Damage +1",
        "Your basic attacks deal 1 more damage.", 1, s -> StatNode.flat(Stat.DAMAGE, 1, s));

    private CommonSkills() {
    }
}
