package io.github.asdru22.fridium.skillTree;

import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.ability.SkillsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Archer;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.stats.Stat;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SkillTreeTest {
    private static SkillsComponent archerSkills() {
        return new SkillsComponent(SkillTrees.of(HeroClass.ARCHER), SkillTrees.START_POINTS);
    }

    @Test
    void layoutPutsChildrenOneColumnRight() {
        var cells = SkillTrees.of(HeroClass.ARCHER).layout();
        var byId = new java.util.HashMap<String, SkillTree.Cell>();
        for (var c : cells) byId.put(c.node().id(), c);
        assertEquals(0, byId.get("damage-1").col());
        assertEquals(1, byId.get("arrow-rain").col());
        assertEquals(1, byId.get("laser").col());
        assertEquals(2, byId.get("laser-range").col());
        assertNotEquals(byId.get("arrow-rain").row(), byId.get("laser").row());
        assertEquals(byId.get("laser").row(), byId.get("laser-range").row());
    }

    @Test
    void damageSkillAddsOneDamage() {
        var stats = new StatsComponent().with(Stat.DAMAGE, 8);
        var skills = archerSkills();
        assertEquals(5, skills.points());
        assertTrue(skills.unlock("damage-1", stats, new AbilitiesComponent()));
        assertEquals(9, stats.value(Stat.DAMAGE), 1e-9);
        assertEquals(4, skills.points());
    }

    @Test
    void childNeedsParentAndPoints() {
        var stats = new StatsComponent();
        var abilities = new AbilitiesComponent();
        var skills = archerSkills();
        assertFalse(skills.unlock("arrow-rain", stats, abilities), "needs damage-1 first");
        assertNull(abilities.get("RRR"));

        skills.unlock("damage-1", stats, abilities);
        assertTrue(skills.unlock("arrow-rain", stats, abilities));
        assertNotNull(abilities.get("RRR"));
        assertTrue(skills.unlock("arrow-rain-arrows", stats, abilities));
        assertEquals(5, stats.value(Stat.ARROW_RAIN_ARROWS), 1e-9);

        // 1 + 2 + 1 spent, 1 left: laser costs 2.
        assertEquals(1, skills.points());
        assertFalse(skills.unlock("laser", stats, abilities));
        assertFalse(skills.unlock("damage-1", stats, abilities), "already unlocked");
    }

    @Test
    void skillsSurviveRespawn() {
        var world = new World();
        var skills = archerSkills();
        var first = Archer.spawn(world, 1, 1, skills);
        var stats = first.getComponent(StatsComponent.class).orElseThrow();
        var abilities = first.getComponent(AbilitiesComponent.class).orElseThrow();
        assertNull(abilities.get("RLL"));
        double before = stats.value(Stat.DAMAGE);
        skills.unlock("damage-1", stats, abilities);
        skills.unlock("laser", stats, abilities);

        var second = Archer.spawn(world, 1, 1, skills);
        assertEquals(before + 1, second.getComponent(StatsComponent.class).orElseThrow().value(Stat.DAMAGE), 1e-9);
        assertNotNull(second.getComponent(AbilitiesComponent.class).orElseThrow().get("RLL"));
        assertEquals(2, skills.points());
    }
}
