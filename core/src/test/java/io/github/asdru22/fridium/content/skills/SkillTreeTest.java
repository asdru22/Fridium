package io.github.asdru22.fridium.content.skills;

import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.ability.SkillsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.entities.Hero;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.stats.Stat;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SkillTreeTest {
    /**
     * Five points, so what the tests below can afford does not change when the starting points do.
     */
    private static SkillsComponent archerSkills() {
        return new SkillsComponent(SkillTrees.of(HeroClass.ARCHER), 5);
    }

    @Test
    void layoutPutsChildrenOneColumnRight() {
        var cells = SkillTrees.of(HeroClass.ARCHER).layout();
        var byNode = new java.util.HashMap<SkillNode, SkillTree.Cell>();
        for (var c : cells) byNode.put(c.node(), c);
        assertEquals(0, byNode.get(CommonSkills.DAMAGE).col());
        assertEquals(1, byNode.get(ArcherSkills.ARROW_RAIN).col());
        assertEquals(1, byNode.get(ArcherSkills.LIGHT_BEAM).col());
        assertEquals(2, byNode.get(ArcherSkills.LIGHT_BEAM_RANGE).col());
        assertNotEquals(byNode.get(ArcherSkills.ARROW_RAIN).row(), byNode.get(ArcherSkills.LIGHT_BEAM).row());
        assertEquals(byNode.get(ArcherSkills.LIGHT_BEAM).row(), byNode.get(ArcherSkills.LIGHT_BEAM_RANGE).row());
    }

    /**
     * The skill tree screen joins each cell to the cells of what it requires, so those must be in the layout.
     */
    @Test
    void everyRequirementHasACellToDrawFrom() {
        for (var heroClass : HeroClass.values()) {
            var cells = SkillTrees.of(heroClass).layout();
            var nodes = cells.stream().map(SkillTree.Cell::node).collect(java.util.stream.Collectors.toSet());
            for (var cell : cells)
                for (var need : cell.node().requires())
                    assertTrue(nodes.contains(need), cell.node().id() + " needs " + need.id());
        }
    }

    /**
     * The test kit starts with every skill: each node is unlocked, and none comes before a node it requires.
     */
    @Test
    void unlockAllUnlocksEveryNodeRequirementsFirst() {
        for (var heroClass : HeroClass.values()) {
            var tree = SkillTrees.of(heroClass);
            var skills = new SkillsComponent(tree, 0);
            skills.unlockAll();
            assertEquals(0, skills.points(), "unlockAll spends no points");
            var order = java.util.List.of(skills.unlockedIds());
            for (var node : tree.nodes()) {
                assertTrue(skills.has(node), node.id() + " unlocked");
                for (var need : node.requires())
                    assertTrue(order.indexOf(need.id()) < order.indexOf(node.id()),
                        node.id() + " after " + need.id());
            }
        }
    }

    @Test
    void damageSkillAddsOneDamage() {
        var stats = new StatsComponent().with(Stat.DAMAGE, 8);
        var skills = archerSkills();
        assertEquals(5, skills.points());
        assertTrue(skills.unlock(CommonSkills.DAMAGE, stats, new AbilitiesComponent()));
        assertEquals(9, stats.value(Stat.DAMAGE), 1e-9);
        assertEquals(4, skills.points());
    }

    @Test
    void childNeedsParentAndPoints() {
        var stats = new StatsComponent();
        var abilities = new AbilitiesComponent();
        var skills = archerSkills();
        assertFalse(skills.unlock(ArcherSkills.ARROW_RAIN, stats, abilities), "needs damage-1 first");
        assertNull(abilities.get("RRR"));

        skills.unlock(CommonSkills.DAMAGE, stats, abilities);
        assertTrue(skills.unlock(ArcherSkills.ARROW_RAIN, stats, abilities));
        assertNotNull(abilities.get("RRR"));
        assertTrue(skills.unlock(ArcherSkills.ARROW_RAIN_ARROWS, stats, abilities));
        assertEquals(5, stats.value(Stat.ARROW_RAIN_ARROWS), 1e-9);

        // 1 + 2 + 1 spent, 1 left: laser costs 2.
        assertEquals(1, skills.points());
        assertFalse(skills.unlock(ArcherSkills.LIGHT_BEAM, stats, abilities));
        assertFalse(skills.unlock(CommonSkills.DAMAGE, stats, abilities), "already unlocked");
    }

    @Test
    void skillsSurviveRespawn() {
        var world = new World();
        var skills = archerSkills();
        var first = Hero.spawn(world, Heroes.ARCHER, 1, 1, skills);
        var stats = first.getComponent(StatsComponent.class).orElseThrow();
        var abilities = first.getComponent(AbilitiesComponent.class).orElseThrow();
        assertNull(abilities.get("RLL"));
        double before = stats.value(Stat.DAMAGE);
        skills.unlock(CommonSkills.DAMAGE, stats, abilities);
        skills.unlock(ArcherSkills.LIGHT_BEAM, stats, abilities);
        // Percent bonuses from the starting items scale the flat skill, so compare with the first hero, not before + 1.
        double withSkills = stats.value(Stat.DAMAGE);
        assertTrue(withSkills > before);

        var second = Hero.spawn(world, Heroes.ARCHER, 1, 1, skills);
        assertEquals(withSkills, second.getComponent(StatsComponent.class).orElseThrow().value(Stat.DAMAGE), 1e-9);
        assertNotNull(second.getComponent(AbilitiesComponent.class).orElseThrow().get("RLL"));
        assertEquals(2, skills.points());
    }
}
