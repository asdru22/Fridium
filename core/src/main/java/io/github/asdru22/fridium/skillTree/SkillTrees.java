package io.github.asdru22.fridium.skillTree;

import io.github.asdru22.fridium.abilities.ArrowRainAbility;
import io.github.asdru22.fridium.abilities.DashAbility;
import io.github.asdru22.fridium.abilities.LaserAbility;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.stats.StatNode;

import java.util.Map;

/**
 * The skill tree of each {@link HeroClass}. Every hero starts with no abilities: they are unlocked here, below
 * {@link #DAMAGE}.
 */
public final class SkillTrees {
    /**
     * Skill points every new player starts with.
     */
    public static final int START_POINTS = 5;
    public static final String DAMAGE = "damage-1";

    private static final SkillNode DAMAGE_NODE = SkillNode.of(DAMAGE, 1, s -> StatNode.flat(Stat.DAMAGE, 1, s));

    private static final Map<HeroClass, SkillTree> TREES = Map.of(
        HeroClass.ARCHER, SkillTree.of(
            DAMAGE_NODE,
            SkillNode.ability("arrow-rain", 2, "RRR", new ArrowRainAbility(), DAMAGE),
            SkillNode.of("arrow-rain-arrows", 1, s -> StatNode.flat(Stat.ARROW_RAIN_ARROWS, 5, s), "arrow-rain"),
            SkillNode.ability("laser", 2, "RLL", new LaserAbility(), DAMAGE),
            SkillNode.of("laser-range", 1, s -> StatNode.flat(Stat.LASER_RANGE, 5, s), "laser")),
        HeroClass.WARRIOR, SkillTree.of(
            DAMAGE_NODE,
            SkillNode.ability("dash", 2, "RRR", new DashAbility(), DAMAGE)));

    private SkillTrees() {
    }

    public static SkillTree of(HeroClass hero) {
        return TREES.get(hero);
    }
}
