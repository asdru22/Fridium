package io.github.asdru22.fridium.ui;

import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.enchantments.Enchantments;
import io.github.asdru22.fridium.content.items.TestItems;
import io.github.asdru22.fridium.content.skills.ArcherSkills;
import io.github.asdru22.fridium.content.skills.PaladinSkills;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.text.TestText;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(TestItems.class)
class DescriptionsTest {
    @BeforeAll
    static void load() {
        TestText.load();
    }

    @Test
    void placeholdersTakeCompactNumbers() {
        assertEquals("Deals 12.4m damage in 1.5s",
            Descriptions.fill("test", "Deals {damage} damage in {cooldown}s", Map.of("damage", 12_400_000.0, "cooldown", 1.5)));
    }

    @Test
    void aMissingNumberNamesTheTextAndPlaceholder() {
        var e = assertThrows(IllegalArgumentException.class,
            () -> Descriptions.fill("skill.test.description", "Deals {damage} damage", Map.of()));
        assertTrue(e.getMessage().contains("skill.test.description"));
        assertTrue(e.getMessage().contains("{damage}"));
    }

    @Test
    void abilityDamageFollowsTheHerosStatsAndCostFollows() {
        var plain = Descriptions.of(PaladinSkills.DASH.description(), new StatsComponent());
        var strong = Descriptions.of(PaladinSkills.DASH.description(), new StatsComponent().with(Stat.ABILITY_DAMAGE, 5));
        assertTrue(plain.contains("dealing 10 damage"), plain);
        assertTrue(strong.contains("dealing 15 damage"), strong);
        assertTrue(strong.endsWith(" Costs 30 mana."), strong);
    }

    @Test
    void statSkillNamesItsOwnModifier() {
        assertEquals("Raises your max mana by 20.",
            Descriptions.of(ArcherSkills.TOTEM_MASTERY.description(), new StatsComponent()));
    }

    @Test
    void artefactCooldownFollowsCooldownReduction() {
        var text = Descriptions.of(TestItems.ORB.description(1),
            new StatsComponent().with(Stat.COOLDOWN_REDUCTION, 50));
        assertTrue(text.contains("Recharges in 1.5s."), text);
    }

    @Test
    void enchantmentNamesItsNumbersAtItsLevel() {
        assertEquals("+8% dodge chance", Descriptions.of(Enchantments.EVASION.description(2, 1), new StatsComponent()));
        assertEquals("+15 defense", Descriptions.of(Enchantments.PROTECTION.description(3, 1), new StatsComponent()));
        assertEquals("Deals 6 damage back to attackers",
            Descriptions.of(Enchantments.THORNS.description(3, 1), new StatsComponent()));
    }
}
