package io.github.asdru22.fridium.skillTree;

import io.github.asdru22.fridium.abilities.ArrowRainAbility;
import io.github.asdru22.fridium.abilities.DashAbility;
import io.github.asdru22.fridium.abilities.LightBeamAbility;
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
    public static final String DAMAGE = "damage-1";

    private static final SkillNode DAMAGE_NODE = SkillNode.of(DAMAGE, "Damage +1",
        "Your basic attacks deal 1 more damage.", 1, s -> StatNode.flat(Stat.DAMAGE, 1, s));

    private static final Map<HeroClass, SkillTree> TREES = Map.of(
        HeroClass.ARCHER, SkillTree.of(
            DAMAGE_NODE,
            SkillNode.ability("arrow-rain", "Calls down a rain of arrows around the cursor.", 2, "RRR",
                new ArrowRainAbility(), DAMAGE),
            SkillNode.of("arrow-rain-arrows", "Rain Arrows", "Arrow Rain drops 5 more arrows.", 1,
                s -> StatNode.flat(Stat.ARROW_RAIN_ARROWS, 30, s), "arrow-rain"),
            SkillNode.ability("light-beam", "Fires a bolt of light that pierces through 5 enemies.", 2, "RLL",
                new LightBeamAbility(), DAMAGE),
            SkillNode.of("ligh-beam-range", "Light Beam Range", "Laser reaches 5 tiles farther.", 1,
                s -> StatNode.flat(Stat.LIGHT_BEAM_RANGE, 5, s), "light-beam")),
        HeroClass.WARRIOR, SkillTree.of(
            DAMAGE_NODE,
            SkillNode.ability("dash", "Dashes toward the cursor, hurting everything on the way.", 2, "RRR",
                new DashAbility(), DAMAGE)));

    private SkillTrees() {
    }

    public static SkillTree of(HeroClass hero) {
        return TREES.get(hero);
    }
}
