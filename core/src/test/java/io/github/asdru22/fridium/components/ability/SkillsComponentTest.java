package io.github.asdru22.fridium.components.ability;

import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.abilities.Abilities;
import io.github.asdru22.fridium.content.skills.Shut;
import io.github.asdru22.fridium.content.skills.SkillNode;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static io.github.asdru22.fridium.content.skills.TestSkills.*;
import static org.junit.jupiter.api.Assertions.*;

class SkillsComponentTest {
    private final StatsComponent stats = new StatsComponent();
    private final AbilitiesComponent abilities = new AbilitiesComponent();

    /**
     * A hero with the root of the forked tree unlocked and points to spare.
     */
    private static SkillsComponent forked() {
        return SkillsComponent.owning(FORKED, List.of(ROOT), 20);
    }

    @Test
    void unlockingOneRivalLocksTheOther() {
        var skills = forked();
        assertTrue(skills.canUnlock(RIGHT));
        assertTrue(skills.unlock(LEFT, stats, abilities));
        assertEquals(Optional.of(LEFT), skills.lockedBy(RIGHT));
        assertFalse(skills.canUnlock(RIGHT));
        assertFalse(skills.unlock(RIGHT, stats, abilities));
        assertTrue(skills.lockedBy(OTHER).isEmpty());
    }

    @Test
    void anyChildUnlocksAfterEitherParent() {
        for (var parent : List.of(LEFT, RIGHT)) {
            var skills = forked();
            assertFalse(skills.canUnlock(JOIN), "needs one of its parents");
            skills.unlock(parent, stats, abilities);
            assertTrue(skills.unlock(JOIN, stats, abilities));
        }
    }

    @Test
    void missingPointsAreTheLastReason() {
        var skills = SkillsComponent.owning(FORKED, List.of(), 0);
        assertEquals(Optional.of(new Shut.Points(1)), skills.shut(ROOT));
        assertEquals(Optional.of(new Shut.Needs(List.of(ROOT), false)), skills.shut(LEFT));
        skills.grantPoints(1);
        assertTrue(skills.shut(ROOT).isEmpty());
        assertTrue(skills.unlock(ROOT, stats, abilities));
        assertTrue(skills.shut(ROOT).isEmpty(), "nothing shuts what is unlocked");
        assertFalse(skills.canUnlock(ROOT));
    }

    @Test
    void aChangeBindsOverTheAbilityItChanges() {
        var skills = SkillsComponent.owning(ARCHETYPES, List.of(DASH, DEVOTION, TOTEM), 20);
        skills.apply(stats, abilities);
        assertSame(Abilities.SENTRY_TOTEM, abilities.get("RRL"));
        assertTrue(skills.unlock(MENDING, stats, abilities));
        assertSame(Abilities.HEALING_TOTEM, abilities.get("RRL"));
        assertSame(Abilities.DASH, abilities.get("RRR"));
    }

    /**
     * What a save keeps is the ids, in unlock order; a new body then has to get the change after its ability.
     */
    @Test
    void aSavedOrderIsUnlockedAndAppliedInThatOrder() {
        var order = List.of(DASH, DEVOTION, TOTEM, MENDING, LASTING, STURDY, TWIN);
        var saved = SkillsComponent.owning(ARCHETYPES, order, 3).unlockedIds();
        var picked = List.of(saved).stream().map(ARCHETYPES::require).toList();
        var loaded = SkillsComponent.owning(ARCHETYPES, picked, 3);
        assertArrayEquals(order.stream().map(SkillNode::id).toArray(), loaded.unlockedIds());
        assertEquals(3, loaded.points());
        loaded.apply(stats, abilities);
        assertSame(Abilities.HEALING_TOTEM, abilities.get("RRL"));
    }

    @Test
    void anOrderThatCannotBeUnlockedIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> SkillsComponent.owning(ARCHETYPES, List.of(TOTEM, DASH), 0));
        assertThrows(IllegalArgumentException.class,
            () -> SkillsComponent.owning(ARCHETYPES, List.of(DASH, TOTEM, DEVOTION, MENDING, TWIN), 0), "gate");
        assertThrows(IllegalArgumentException.class, () -> SkillsComponent.owning(ARCHETYPES, List.of(ROOT), 0),
            "another tree's skill");
    }
}
