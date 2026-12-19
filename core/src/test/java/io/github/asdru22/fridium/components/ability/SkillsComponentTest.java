package io.github.asdru22.fridium.components.ability;

import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.skills.CommonSkills;
import io.github.asdru22.fridium.content.skills.SkillTrees;
import io.github.asdru22.fridium.content.skills.PaladinSkills;
import io.github.asdru22.fridium.net.HeroClass;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class SkillsComponentTest {
    private final StatsComponent stats = new StatsComponent();
    private final AbilitiesComponent abilities = new AbilitiesComponent();

    /**
     * A paladin with damage-1 unlocked and points to spare.
     */
    private SkillsComponent paladin() {
        var skills = new SkillsComponent(SkillTrees.of(HeroClass.PALADIN), 20);
        assertTrue(skills.unlock(CommonSkills.DAMAGE, stats, abilities));
        return skills;
    }

    @Test
    void unlockingOneRivalLocksTheOther() {
        var skills = paladin();
        assertTrue(skills.canUnlock(PaladinSkills.SENTRY_TOTEM));
        assertTrue(skills.unlock(PaladinSkills.SPIKE_TOTEM, stats, abilities));
        assertEquals(Optional.of(PaladinSkills.SPIKE_TOTEM), skills.lockedBy(PaladinSkills.SENTRY_TOTEM));
        assertFalse(skills.canUnlock(PaladinSkills.SENTRY_TOTEM));
        assertFalse(skills.unlock(PaladinSkills.SENTRY_TOTEM, stats, abilities));
        assertTrue(skills.lockedBy(PaladinSkills.DASH).isEmpty());
    }

    @Test
    void anyChildUnlocksAfterEitherParent() {
        var spike = paladin();
        assertFalse(spike.canUnlock(PaladinSkills.HEALING_TOTEM), "needs one of its parents");
        spike.unlock(PaladinSkills.SPIKE_TOTEM, stats, abilities);
        assertTrue(spike.unlock(PaladinSkills.HEALING_TOTEM, stats, abilities));

        var sentry = paladin();
        sentry.unlock(PaladinSkills.SENTRY_TOTEM, stats, abilities);
        assertTrue(sentry.unlock(PaladinSkills.HEALING_TOTEM, stats, abilities));
    }
}
