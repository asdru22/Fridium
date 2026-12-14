package io.github.asdru22.fridium.content.skills;

import io.github.asdru22.fridium.net.HeroClass;

import java.util.EnumMap;
import java.util.Map;

/**
 * The skill tree of each {@link HeroClass}, from {@link ArcherSkills} and {@link WarriorSkills}. Every hero starts
 * with no abilities: they are unlocked in these trees, below {@link CommonSkills#DAMAGE}. Both the server and the
 * clients read these, so a client can draw the tree without being sent it.
 */
public final class SkillTrees {
    /**
     * Skill points every new player starts with.
     */
    public static final int START_POINTS = 60;

    private static final Map<HeroClass, SkillTree> TREES = new EnumMap<>(HeroClass.class);

    static {
        TREES.put(HeroClass.ARCHER, ArcherSkills.TREE);
        TREES.put(HeroClass.WARRIOR, WarriorSkills.TREE);
        for (var heroClass : HeroClass.values())
            if (!TREES.containsKey(heroClass)) throw new IllegalStateException("No skill tree for " + heroClass);
    }

    private SkillTrees() {
    }

    public static SkillTree of(HeroClass hero) {
        return TREES.get(hero);
    }
}
