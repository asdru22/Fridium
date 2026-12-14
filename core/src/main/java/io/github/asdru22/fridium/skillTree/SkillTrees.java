package io.github.asdru22.fridium.skillTree;

import io.github.asdru22.fridium.abilities.Abilities;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.stats.StatNode;

import java.util.Map;

/**
 * The skill tree of each {@link HeroClass}. Every hero starts with no abilities: they are unlocked here, below
 * {@link #DAMAGE}. Both the server and the clients read these, so a client can draw the tree without being sent it.
 */
public final class SkillTrees {
    /**
     * Skill points every new player starts with.
     */
    public static final int START_POINTS = 60;
    public static final SkillNode DAMAGE = SkillNode.of("damage-1", "Damage +1",
        "Your basic attacks deal 1 more damage.", 1, s -> StatNode.flat(Stat.DAMAGE, 1, s));

    public static final SkillNode ARROW_RAIN = SkillNode.ability("arrow-rain",
        "Calls down a rain of arrows around the cursor.", 2, "RRR", Abilities.ARROW_RAIN, DAMAGE);
    public static final SkillNode ARROW_RAIN_ARROWS = SkillNode.of("arrow-rain-arrows", "Rain Arrows",
        "Arrow Rain drops 5 more arrows.", 1, s -> StatNode.flat(Stat.ARROW_RAIN_ARROWS, 30, s), ARROW_RAIN);
    public static final SkillNode LIGHT_BEAM = SkillNode.ability("light-beam",
        "Fires a bolt of light that pierces through 5 enemies.", 2, "RLL", Abilities.LIGHT_BEAM, DAMAGE);
    public static final SkillNode LIGHT_BEAM_RANGE = SkillNode.of("light-beam-range", "Light Beam Range",
        "Laser reaches 5 tiles farther.", 1, s -> StatNode.flat(Stat.LIGHT_BEAM_RANGE, 5, s), LIGHT_BEAM);
    public static final SkillNode DASH = SkillNode.ability("dash",
        "Dashes toward the cursor, hurting everything on the way.", 2, "RRR", Abilities.DASH, DAMAGE);

    private static final Map<HeroClass, SkillTree> TREES = Map.of(
        HeroClass.ARCHER, SkillTree.of(DAMAGE, ARROW_RAIN, ARROW_RAIN_ARROWS, LIGHT_BEAM, LIGHT_BEAM_RANGE),
        HeroClass.WARRIOR, SkillTree.of(DAMAGE, DASH));

    private SkillTrees() {
    }

    public static SkillTree of(HeroClass hero) {
        return TREES.get(hero);
    }
}
