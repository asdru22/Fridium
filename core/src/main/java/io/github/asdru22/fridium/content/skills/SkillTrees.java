package io.github.asdru22.fridium.content.skills;

import io.github.asdru22.fridium.content.Registry;
import io.github.asdru22.fridium.net.HeroClass;

/**
 * The skill tree of each {@link HeroClass}, from {@link ArcherSkills}, {@link PaladinSkills}, {@link MageSkills}
 * and {@link RougeSkills}. Every hero starts
 * with no abilities: they are unlocked in these trees, below {@link CommonSkills#DAMAGE}. Both the server and the
 * clients read these, so a client can draw the tree without being sent it.
 */
public final class SkillTrees {
    /**
     * Skill points every new player starts with.
     */
    public static final int START_POINTS = 0;

    /**
     * Each tree registers itself as {@link SkillTree#of} builds it; every class holding one is listed here so a lookup
     * sees them all. Every {@link HeroClass} needs one.
     */
    static final Registry<HeroClass, SkillTree> REGISTRY = new Registry<>("skill tree", SkillTree::hero)
        .loadedFrom(ArcherSkills.class, PaladinSkills.class, MageSkills.class, RougeSkills.class)
        .requiring(HeroClass.values());

    private SkillTrees() {
    }

    public static SkillTree of(HeroClass hero) {
        return REGISTRY.get(hero);
    }
}
