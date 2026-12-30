package io.github.asdru22.fridium.systems.render.hud.window;

import io.github.asdru22.fridium.components.ability.SkillsComponent;
import io.github.asdru22.fridium.content.skills.PaladinSkills;
import io.github.asdru22.fridium.content.skills.SkillTrees;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.progression.HeroClass;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The client's side of the Druid, against skills reported as the server would.
 */
class ResetChoiceTest {
    private static final int DRUID = 7;
    private final SkillsComponent skills = new SkillsComponent(SkillTrees.of(HeroClass.PALADIN), 0);
    private final List<Protocol.ResetSkills> sent = new ArrayList<>();
    private final ResetChoice choice = new ResetChoice(skills, sent::add);

    @BeforeEach
    void open() {
        report(4, PaladinSkills.DASH.id(), PaladinSkills.TOUGHNESS.id(), PaladinSkills.SHARP_EDGE.id());
        choice.visit(DRUID);
    }

    private void report(int points, String... ids) {
        skills.sync(points, ids);
        choice.skillsChanged();
    }

    @Test
    void itTellsThePointsThatComeBackNotThoseAlreadyThere() {
        assertEquals(3, choice.points());
    }

    @Test
    void theFirstPressOnlyAsksAndTheSecondSendsOnce() {
        choice.press();
        assertTrue(choice.sure());
        assertTrue(sent.isEmpty());
        choice.press();
        assertEquals(1, sent.size());
        assertEquals(DRUID, sent.getFirst().npc);
        assertFalse(choice.canPress(), "until the server answers");
        choice.press();
        choice.press();
        assertEquals(1, sent.size());
        assertEquals(3, choice.points(), "nothing changes before that");
    }

    @Test
    void withoutASkillThereIsNothingToPress() {
        report(7);
        assertEquals(0, choice.points());
        assertFalse(choice.canPress());
        choice.press();
        choice.press();
        assertFalse(choice.sure());
        assertTrue(sent.isEmpty());
    }

    @Test
    void afterAResetItCanBeAskedAgainOnceThereIsASkill() {
        choice.press();
        choice.press();
        report(7);
        report(6, PaladinSkills.DASH.id());
        assertEquals(1, choice.points());
        choice.press();
        choice.press();
        assertEquals(2, sent.size());
    }

    @Test
    void closingTheWindowOrAnotherSkillTakesTheFirstPressBack() {
        choice.press();
        choice.visit(Protocol.NpcVisit.NONE);
        choice.visit(DRUID);
        assertFalse(choice.sure());
        choice.press();
        report(3, PaladinSkills.DASH.id(), PaladinSkills.TOUGHNESS.id());
        assertFalse(choice.sure());
        assertTrue(sent.isEmpty());
    }
}
