package io.github.asdru22.fridium.content.skills;

import io.github.asdru22.fridium.combat.perks.QuickReload;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.abilities.Abilities;
import io.github.asdru22.fridium.content.abilities.AbilityUpgrade;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.stats.StatNode;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SkillNodeBuilderTest {
    private record Wider(double tiles) implements AbilityUpgrade {
        @Override
        public Map<String, Double> args(StatsComponent stats) {
            return Map.of("tiles", tiles);
        }
    }

    private static SkillNodeBuilder upgrade() {
        return SkillNode.builder("wider", SkillKind.UPGRADE).in(TestSkills.WARDEN).at(0, 2).below(TestSkills.DEVOTION);
    }

    private static Map<String, Double> args(SkillNode node) {
        return node.description().args().args(new StatsComponent());
    }

    @Test
    void itsUpgradesReachTheHeroAndItsDescription() {
        var node = upgrade().touches(TestSkills.TOTEM).stats(s -> StatNode.flat(Stat.TOTEM_SECONDS, 4, s))
            .upgrades(new Wider(2)).build();
        var abilities = new AbilitiesComponent();
        node.grant().accept(abilities);

        assertEquals(List.of(new Wider(2)), abilities.upgrades(Wider.class));
        assertEquals(Map.of("tiles", 2.0, "totem_seconds", 4.0), args(node));
    }

    @Test
    void aChangeBindsItsAbilityAndUpgradesItToo() {
        var node = SkillNode.builder("mending", SkillKind.CHANGE).in(TestSkills.WARDEN).at(0, 3)
            .below(TestSkills.DEVOTION).changes(TestSkills.TOTEM, Abilities.HEALING_TOTEM).upgrades(new Wider(2)).build();
        var abilities = new AbilitiesComponent();
        node.grant().accept(abilities);

        assertSame(Abilities.HEALING_TOTEM, abilities.get(TestSkills.TOTEM.combo()));
        assertEquals(List.of(new Wider(2)), abilities.upgrades(Wider.class));
        assertEquals(2, args(node).get("tiles"));
        assertTrue(args(node).containsKey("mana"), "still names the ability's own numbers");
    }

    @Test
    void anUpgradeOfNoAbilityIsRefused() {
        var node = upgrade().upgrades(new Wider(2));
        assertThrows(IllegalArgumentException.class, node::build);
    }

    @Test
    void itsPerksAreKeptAndDescribedOnceIfTheyUpgradeToo() {
        var reload = new QuickReload(0.1, 5);
        var node = upgrade().touches(TestSkills.TOTEM).upgrades(reload).perks(reload).build();
        assertEquals(List.of(reload), node.perks());
        assertEquals(Map.of("cheaper", 10.0, "most", 50.0), args(node));
    }
}
