package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.content.progression.LevelCurve;
import io.github.asdru22.fridium.content.skills.SkillTrees;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.net.HeroClass;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HeroStartTest {
    /**
     * The maxed preset starts with every skill, bought requirements first, and the usual leftover points.
     */
    @Test
    void maxedUnlocksEveryNodeRequirementsFirst() {
        for (var heroClass : HeroClass.values()) {
            var tree = SkillTrees.of(heroClass);
            var skills = HeroStart.MAXED.skills(heroClass);
            assertEquals(SkillTrees.START_POINTS, skills.points());
            var order = List.of(skills.unlockedIds());
            for (var node : tree.nodes()) {
                assertTrue(skills.has(node), node.id() + " unlocked");
                for (var need : node.requires())
                    assertTrue(order.indexOf(need.id()) < order.indexOf(node.id()), node.id() + " after " + need.id());
            }
        }
        assertEquals(LevelCurve.MAX_LEVEL, HeroStart.MAXED.level());
    }

    @Test
    void basicGivesOneWornWeaponAndNothingElse() {
        for (var heroClass : HeroClass.values()) {
            var inventory = HeroStart.BASIC.inventory(heroClass);
            assertNotNull(inventory.equipped(EquipSlot.WEAPON), heroClass + " has a weapon");
            for (int i = 0; i < InventoryComponent.CELLS; i++)
                if (i != InventoryComponent.slotCell(EquipSlot.WEAPON)) assertNull(inventory.get(i), "cell " + i);
            assertEquals(0, HeroStart.BASIC.skills(heroClass).points());
        }
        assertEquals(0, HeroStart.BASIC.level());
    }
}
