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
        SkillPick.ALL.from(PaladinSkills.TREE).forEach(n -> n.grant().accept(abilities));
        assertSame(Abilities.DASH, abilities.get("RRR"));
        assertSame(Abilities.SHIELD_TOTEM, abilities.get("RRL"));
        assertSame(Abilities.BRACE, abilities.get("RLR"));
        assertSame(Abilities.JUDGEMENT, abilities.get("RLL"));
    }

    @Test
    void skippingAnAbilityBlocksNothingBelowIt() {
        var owned = java.util.List.of(PaladinSkills.DASH, PaladinSkills.TOUGHNESS, PaladinSkills.DEEP_RESERVES,
            PaladinSkills.DRILL);
        assertTrue(PaladinSkills.TREE.open(PaladinSkills.JUDGEMENT, owned));
    }
}
