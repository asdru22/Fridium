package io.github.asdru22.fridium.components.ability;

import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.skills.CommonSkills;
import io.github.asdru22.fridium.content.skills.SkillTrees;
import io.github.asdru22.fridium.content.skills.WarriorSkills;
import io.github.asdru22.fridium.net.HeroClass;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class SkillsComponentTest {
    private final StatsComponent stats = new StatsComponent();
    private final AbilitiesComponent abilities = new AbilitiesComponent();

    /**
     * A warrior with damage-1 unlocked and points to spare.
     */
    private SkillsComponent warrior() {
        var skills = new SkillsComponent(SkillTrees.of(HeroClass.WARRIOR), 20);
        assertTrue(skills.unlock(CommonSkills.DAMAGE, stats, abilities));
        return skills;
    }

    @Test
    void unlockingOneRivalLocksTheOther() {
        var skills = warrior();
        assertTrue(skills.canUnlock(WarriorSkills.SENTRY_TOTEM));
        assertTrue(skills.unlock(WarriorSkills.SPIKE_TOTEM, stats, abilities));
        assertEquals(Optional.of(WarriorSkills.SPIKE_TOTEM), skills.lockedBy(WarriorSkills.SENTRY_TOTEM));
        assertFalse(skills.canUnlock(WarriorSkills.SENTRY_TOTEM));
        assertFalse(skills.unlock(WarriorSkills.SENTRY_TOTEM, stats, abilities));
        assertTrue(skills.lockedBy(WarriorSkills.DASH).isEmpty());
    }

    @Test
    void anyChildUnlocksAfterEitherParent() {
        var spike = warrior();
        assertFalse(spike.canUnlock(WarriorSkills.HEALING_TOTEM), "needs one of its parents");
        spike.unlock(WarriorSkills.SPIKE_TOTEM, stats, abilities);
        assertTrue(spike.unlock(WarriorSkills.HEALING_TOTEM, stats, abilities));

        var sentry = warrior();
        sentry.unlock(WarriorSkills.SENTRY_TOTEM, stats, abilities);
        assertTrue(sentry.unlock(WarriorSkills.HEALING_TOTEM, stats, abilities));
    }
}
