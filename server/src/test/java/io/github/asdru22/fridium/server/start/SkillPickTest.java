package io.github.asdru22.fridium.server.start;

import io.github.asdru22.fridium.components.ability.SkillsComponent;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static io.github.asdru22.fridium.content.skills.TestSkills.*;
import static org.junit.jupiter.api.Assertions.*;

class SkillPickTest {
    @Test
    void allTakesTheFirstOfEachRivalSet() {
        assertEquals(List.of(ROOT, LEFT, OTHER, JOIN), SkillPick.ALL.from(FORKED));
    }

    /**
     * The milestone is listed before a skill its gate counts, so one pass over the tree would miss it.
     */
    @Test
    void allPassesGatesInAnOrderThatCanBeUnlocked() {
        var picked = SkillPick.ALL.from(ARCHETYPES);
        assertEquals(Set.of(DASH, TOTEM, DEVOTION, LASTING, MENDING, STURDY, TWIN), Set.copyOf(picked));
        assertDoesNotThrow(() -> SkillsComponent.owning(ARCHETYPES, picked, 0));
    }
}
