package io.github.asdru22.fridium.content.skills;

import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.content.abilities.Abilities;
import io.github.asdru22.fridium.server.SkillPick;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PaladinSkillsTest {
    @Test
    void theSpineBindsTheFourAbilities() {
        var abilities = new AbilitiesComponent();
        PaladinSkills.TREE.nodes().stream().filter(n -> n.archetype() == null).forEach(n -> n.grant().accept(abilities));
        assertSame(Abilities.DASH, abilities.get("RRR"));
        assertSame(Abilities.SHIELD_TOTEM, abilities.get("RRL"));
        assertSame(Abilities.BRACE, abilities.get("RLR"));
        assertSame(Abilities.JUDGEMENT, abilities.get("RLL"));
    }

    @Test
    void mendingTotemTakesTheShieldTotemsCombo() {
        var abilities = new AbilitiesComponent();
        SkillPick.ALL.from(PaladinSkills.TREE).forEach(n -> n.grant().accept(abilities));
        assertSame(Abilities.MENDING_TOTEM, abilities.get("RRL"));
    }

    /**
     * What is built so far sits, costs and hangs together as {@link PlannedPaladin} has it.
     */
    @Test
    void theWardenIsAsPlanned() {
        var planned = PlannedPaladin.tree();
        var built = PaladinSkills.TREE.nodes().stream().filter(n -> n.archetype() == PaladinSkills.WARDEN).toList();
        assertEquals(planned.nodes().stream().filter(n -> n.archetype() == PlannedPaladin.WARDEN).count(), built.size());
        for (var n : built) {
            var plan = planned.require(n.id());
            assertEquals(plan.kind(), n.kind(), n.id());
            assertEquals(plan.spot(), n.spot(), n.id());
            // The planned spine has shorter ids, so skills are matched by cell.
            assertEquals(plan.requires().parents().stream().map(SkillNode::spot).toList(),
                n.requires().parents().stream().map(SkillNode::spot).toList(), n.id());
            assertEquals(plan.touches() == null ? null : plan.touches().spot(),
                n.touches() == null ? null : n.touches().spot(), n.id());
        }
    }

    @Test
    void skippingAnAbilityBlocksNothingBelowIt() {
        var owned = java.util.List.of(PaladinSkills.DASH, PaladinSkills.TOUGHNESS, PaladinSkills.DEEP_RESERVES,
            PaladinSkills.DRILL);
        assertTrue(PaladinSkills.TREE.open(PaladinSkills.JUDGEMENT, owned));
    }
}
