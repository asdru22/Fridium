package io.github.asdru22.fridium.content.skills;

import io.github.asdru22.fridium.content.abilities.Abilities;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.stats.StatNode;

/**
 * The archer's skills and the {@link #TREE} they form.
 */
public final class ArcherSkills {
    public static final SkillNode ARROW_RAIN = SkillNode.ability("arrow-rain", 2, "RRR", Abilities.ARROW_RAIN, CommonSkills.DAMAGE);
    public static final SkillNode ARROW_RAIN_ARROWS = SkillNode.of("arrow-rain-arrows", "Rain Arrows", 1, s -> StatNode.flat(Stat.ARROW_RAIN_ARROWS, 5, s), ARROW_RAIN);
    public static final SkillNode LIGHT_BEAM = SkillNode.ability("light-beam", 2, "RLL", Abilities.LIGHT_BEAM, CommonSkills.DAMAGE);
    public static final SkillNode LIGHT_BEAM_RANGE = SkillNode.of("light-beam-range", "Light Beam Range", 1, s -> StatNode.flat(Stat.LIGHT_BEAM_RANGE, 5, s), LIGHT_BEAM);
    public static final SkillNode LIGHT_BEAM_BOUNCE = SkillNode.of("light-beam-bounce", "Light Beam Bounce", 2, s -> StatNode.flat(Stat.LIGHT_BEAM_BOUNCES, 10, s), LIGHT_BEAM);
    /**
     * Sentry and healing totem share a combo, so the archer picks one ({@link SkillTree#rivals}); either leads to
     * {@link #TOTEM_MASTERY}.
     */
    public static final SkillNode SENTRY_TOTEM = SkillNode.ability("sentry-totem", 2, "RLR", Abilities.SENTRY_TOTEM,
        CommonSkills.DAMAGE);
    public static final SkillNode HEALING_TOTEM = SkillNode.ability("healing-totem", 2, "RLR", Abilities.HEALING_TOTEM,
        CommonSkills.DAMAGE);
    public static final SkillNode TOTEM_MASTERY = SkillNode.of("totem-mastery", "Totem Mastery", 1, s -> StatNode.flat(Stat.MAX_MANA, 20, s),
        Need.any(SENTRY_TOTEM, HEALING_TOTEM));

    public static final SkillTree TREE = SkillTree.of(HeroClass.ARCHER, CommonSkills.DAMAGE, ARROW_RAIN, ARROW_RAIN_ARROWS, LIGHT_BEAM,
        LIGHT_BEAM_RANGE, LIGHT_BEAM_BOUNCE, SENTRY_TOTEM, HEALING_TOTEM, TOTEM_MASTERY);

    private ArcherSkills() {
    }
}
