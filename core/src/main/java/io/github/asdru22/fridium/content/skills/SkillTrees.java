package io.github.asdru22.fridium.content.skills;

import io.github.asdru22.fridium.content.Registry;
import io.github.asdru22.fridium.net.HeroClass;

/**
 * The skill tree of each {@link HeroClass}, each the {@code TREE} of its own class in this package, such as
 * {@link ArcherSkills}. Every hero starts
 * with no abilities: they are unlocked in these trees, below {@link CommonSkills#DAMAGE}. Both the server and the
 * clients read these, so a client can draw the tree without being sent it.
 */
public final class SkillTrees {
    /**
     * Skill points every new player starts with.
     */
    public static final int START_POINTS = 0;

    /**
     * Each tree registers itself as {@link SkillTree#of} builds it; the first lookup loads every class of this package,
     * so it sees them all. Every {@link HeroClass} needs one.
     */
    static final Registry<HeroClass, SkillTree> REGISTRY = new Registry<>("skill tree", SkillTree::hero)
        .loadingPackageOf(SkillTrees.class)
        .requiring(HeroClass.values());

    private SkillTrees() {
    }

    public static SkillTree of(HeroClass hero) {
        return REGISTRY.get(hero);
    }
}
