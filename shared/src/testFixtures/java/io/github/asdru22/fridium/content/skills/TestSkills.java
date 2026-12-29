package io.github.asdru22.fridium.content.skills;

import io.github.asdru22.fridium.content.abilities.Abilities;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.stats.StatNode;

/**
 * Skill trees of the tests' own, so changing a hero's real tree never breaks a test. They are not registered. They sit
 * in this package to reach {@link SkillTree#build}.
 */
public final class TestSkills {
    /**
     * Two abilities with one combo below a stat, either leading to {@link #JOIN}; no archetypes.
     */
    public static final SkillNode ROOT = SkillNode.of("root", 1, s -> StatNode.flat(Stat.DAMAGE, 1, s));
    public static final SkillNode LEFT = SkillNode.ability("left", 2, "RRL", Abilities.SENTRY_TOTEM, ROOT);
    public static final SkillNode RIGHT = SkillNode.ability("right", 2, "RRL", Abilities.HEALING_TOTEM, ROOT);
    public static final SkillNode OTHER = SkillNode.ability("other", 2, "RRR", Abilities.DASH, ROOT);
    public static final SkillNode JOIN = SkillNode.ability("join", 2, "RLL", Abilities.LIGHT_BEAM, Need.any(LEFT, RIGHT));
    public static final SkillTree FORKED = SkillTree.build(HeroClass.PALADIN, ROOT, LEFT, RIGHT, OTHER, JOIN);

    public static final Archetype WARDEN = new Archetype("test-warden", Archetype.Role.SUPPORT);
    public static final Archetype BULWARK = new Archetype("test-bulwark", Archetype.Role.TANK);
    public static final SkillNode DASH = SkillNode.builder("dash", SkillKind.ABILITY).at(1, 0)
        .casts("RRR", Abilities.DASH).build();
    public static final SkillNode TOTEM = SkillNode.builder("totem", SkillKind.ABILITY).at(1, 1).below(DASH)
        .casts("RRL", Abilities.SENTRY_TOTEM).build();
    public static final SkillNode DEVOTION = SkillNode.builder("devotion", SkillKind.STAT).in(WARDEN).at(0, 1).below(DASH)
        .stats(s -> StatNode.flat(Stat.MAX_MANA, 10, s)).build();
    public static final SkillNode LASTING = SkillNode.builder("lasting", SkillKind.UPGRADE).in(WARDEN).at(0, 2)
        .below(DEVOTION).touches(TOTEM).build();
    /**
     * Hangs below a skill that needs no totem, so only what it touches asks for one.
     */
    public static final SkillNode MENDING = SkillNode.builder("mending", SkillKind.CHANGE).in(WARDEN).at(0, 3)
        .below(DEVOTION).changes(TOTEM, Abilities.HEALING_TOTEM).build();
    /**
     * Listed before {@link #STURDY}, which its gate needs: listing order is not always an order to unlock in.
     */
    public static final SkillNode TWIN = SkillNode.builder("twin", SkillKind.MILESTONE).in(WARDEN).at(0, 4).below(MENDING)
        .touches(TOTEM).build();
    public static final SkillNode STURDY = SkillNode.builder("sturdy", SkillKind.UPGRADE).in(WARDEN).at(1, 4)
        .below(LASTING).touches(TOTEM).build();
    public static final SkillNode TAUNT = SkillNode.builder("taunt", SkillKind.CHANGE).in(BULWARK).at(2, 3).below(DASH)
        .changes(TOTEM, Abilities.ARROW_RAIN).build();
    /**
     * Two archetypes beside a spine of two abilities; {@link #MENDING} and {@link #TAUNT} both change the totem.
     */
    public static final SkillTree ARCHETYPES = SkillTree.build(HeroClass.PALADIN, DASH, TOTEM, DEVOTION, LASTING, MENDING,
        TWIN, STURDY, TAUNT);

    private TestSkills() {
    }
}
