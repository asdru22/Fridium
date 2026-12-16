package io.github.asdru22.fridium.content.skills;

import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.ability.SkillsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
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
                for (var need : cell.node().requires().parents())
                    assertTrue(nodes.contains(need), cell.node().id() + " needs " + need.id());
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
        var inventory = new InventoryComponent(HeroClass.ARCHER);
        var first = Hero.spawn(world, Heroes.ARCHER, 1, 1, skills, inventory);
        var stats = first.getComponent(StatsComponent.class).orElseThrow();
        var abilities = first.getComponent(AbilitiesComponent.class).orElseThrow();
        assertNull(abilities.get("RLL"));
        double before = stats.value(Stat.DAMAGE);
        skills.unlock(CommonSkills.DAMAGE, stats, abilities);
        skills.unlock(ArcherSkills.LIGHT_BEAM, stats, abilities);
        // Percent bonuses from the starting items scale the flat skill, so compare with the first hero, not before + 1.
        double withSkills = stats.value(Stat.DAMAGE);
        assertTrue(withSkills > before);

        var second = Hero.spawn(world, Heroes.ARCHER, 1, 1, skills, inventory);
        assertEquals(withSkills, second.getComponent(StatsComponent.class).orElseThrow().value(Stat.DAMAGE), 1e-9);
        assertNotNull(second.getComponent(AbilitiesComponent.class).orElseThrow().get("RLL"));
        assertEquals(2, skills.points());
    }

    private static SkillNode stat(String id, Need need) {
        return SkillNode.of(id, id, "", 1, s -> io.github.asdru22.fridium.stats.StatNode.empty(), need);
    }

    private static SkillNode ability(String id, String combo, Need need) {
        return SkillNode.ability(id, "", 1, combo, io.github.asdru22.fridium.abilities.Abilities.DASH, need);
    }

    @Test
    void childrenAreDerivedFromNeeds() {
        var tree = SkillTrees.of(HeroClass.WARRIOR);
        assertEquals(java.util.List.of(WarriorSkills.HEALING_TOTEM), tree.children(WarriorSkills.SPIKE_TOTEM));
        assertEquals(java.util.List.of(WarriorSkills.HEALING_TOTEM), tree.children(WarriorSkills.SENTRY_TOTEM));
        assertTrue(tree.children(CommonSkills.DAMAGE).contains(WarriorSkills.DASH));
        assertTrue(tree.children(WarriorSkills.HEALING_TOTEM).isEmpty());
    }

    @Test
    void abilitiesWithOneComboAreRivals() {
        var tree = SkillTrees.of(HeroClass.WARRIOR);
        assertEquals(java.util.List.of(WarriorSkills.SENTRY_TOTEM), tree.rivals(WarriorSkills.SPIKE_TOTEM));
        assertEquals(java.util.List.of(WarriorSkills.SPIKE_TOTEM), tree.rivals(WarriorSkills.SENTRY_TOTEM));
        assertTrue(tree.rivals(WarriorSkills.DASH).isEmpty());
        assertTrue(tree.rivals(CommonSkills.DAMAGE).isEmpty(), "not an ability");
    }

    @Test
    void anyChildSitsRightOfItsDeepestParent() {
        var cells = SkillTrees.of(HeroClass.ARCHER).layout();
        var byNode = new java.util.HashMap<SkillNode, SkillTree.Cell>();
        for (var c : cells) byNode.put(c.node(), c);
        assertEquals(2, byNode.get(ArcherSkills.TOTEM_MASTERY).col());
    }

    @Test
    void treeNeedingAllOfTwoRivalsIsRefused() {
        var a = ability("a", "RRR", Need.none());
        var b = ability("b", "RRR", Need.none());
        var both = stat("both", Need.all(a, b));
        assertThrows(IllegalArgumentException.class, () -> SkillTree.build(HeroClass.ARCHER, a, b, both));
    }

    @Test
    void treeWhoseEveryWayInNeedsRivalsIsRefused() {
        var a = ability("a", "RRR", Need.none());
        var b = ability("b", "RRR", Need.none());
        var c = ability("c", "RLL", Need.none());
        var afterA = stat("after-a", Need.all(a));
        // A skill below a, with a's combo: a and it can never both be unlocked.
        var rivalOfParent = ability("rival-of-a", "RRR", Need.all(afterA));
        assertThrows(IllegalArgumentException.class, () -> SkillTree.build(HeroClass.ARCHER, a, b, afterA, rivalOfParent));
        var join = stat("join", Need.any(a, b));
        var needsJoinAndC = stat("ok", Need.all(join, c));
        assertDoesNotThrow(() -> SkillTree.build(HeroClass.ARCHER, a, b, c, join, needsJoinAndC));
    }

    @Test
    void anyOfNothingIsRefused() {
        assertThrows(IllegalArgumentException.class, Need::any);
    }
}
