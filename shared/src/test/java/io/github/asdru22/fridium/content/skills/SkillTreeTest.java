package io.github.asdru22.fridium.content.skills;

import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.ability.SkillsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.content.abilities.Abilities;
import io.github.asdru22.fridium.content.items.ArcherWeapons;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.entities.Hero;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.stats.Stat;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class SkillTreeTest {
    /**
     * Five points, so what the tests below can afford does not change when the starting points do.
     */
    private static SkillsComponent archerSkills() {
        return new SkillsComponent(SkillTrees.of(HeroClass.ARCHER), 5);
    }

    @Test
    void layoutPutsChildrenOneRowDown() {
        var cells = SkillTrees.of(HeroClass.ARCHER).layout();
        var byNode = new java.util.HashMap<SkillNode, SkillTree.Cell>();
        for (var c : cells) byNode.put(c.node(), c);
        assertEquals(0, byNode.get(CommonSkills.DAMAGE).row());
        assertEquals(1, byNode.get(ArcherSkills.ARROW_RAIN).row());
        assertEquals(1, byNode.get(ArcherSkills.LIGHT_BEAM).row());
        assertEquals(2, byNode.get(ArcherSkills.LIGHT_BEAM_RANGE).row());
        assertNotEquals(byNode.get(ArcherSkills.ARROW_RAIN).col(), byNode.get(ArcherSkills.LIGHT_BEAM).col());
        assertEquals(byNode.get(ArcherSkills.LIGHT_BEAM).col(), byNode.get(ArcherSkills.LIGHT_BEAM_RANGE).col());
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
    void damageSkillAddsATenth() {
        var stats = new StatsComponent().with(Stat.DAMAGE, 8);
        var skills = archerSkills();
        assertEquals(5, skills.points());
        assertTrue(skills.unlock(CommonSkills.DAMAGE, stats, new AbilitiesComponent()));
        assertEquals(8.8, stats.value(Stat.DAMAGE), 1e-9);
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
        // The damage is all the weapon's, and the skill a share of it.
        int cell = inventory.firstFree();
        assertTrue(inventory.store(ItemInstance.plain(ArcherWeapons.BOW)));
        assertTrue(inventory.move(cell, InventoryComponent.slotCell(EquipSlot.WEAPON)));
        var first = Hero.spawn(world, Heroes.ARCHER, 1, 1, skills, inventory);
        var stats = first.getComponent(StatsComponent.class).orElseThrow();
        var abilities = first.getComponent(AbilitiesComponent.class).orElseThrow();
        assertNull(abilities.get("RLL"));
        double before = stats.value(Stat.DAMAGE);
        skills.unlock(CommonSkills.DAMAGE, stats, abilities);
        skills.unlock(ArcherSkills.LIGHT_BEAM, stats, abilities);
        double withSkills = stats.value(Stat.DAMAGE);
        assertTrue(withSkills > before);

        var second = Hero.spawn(world, Heroes.ARCHER, 1, 1, skills, inventory);
        assertEquals(withSkills, second.getComponent(StatsComponent.class).orElseThrow().value(Stat.DAMAGE), 1e-9);
        assertNotNull(second.getComponent(AbilitiesComponent.class).orElseThrow().get("RLL"));
        assertEquals(2, skills.points());
    }

    private static SkillNode stat(String id, Need need) {
        return SkillNode.of(id, 1, s -> io.github.asdru22.fridium.stats.StatNode.empty(), need);
    }

    private static SkillNode ability(String id, String combo, Need need) {
        return SkillNode.ability(id, 1, combo, io.github.asdru22.fridium.content.abilities.Abilities.DASH, need);
    }

    @Test
    void childrenAreDerivedFromNeeds() {
        var tree = TestSkills.FORKED;
        assertEquals(List.of(TestSkills.JOIN), tree.children(TestSkills.LEFT));
        assertEquals(List.of(TestSkills.JOIN), tree.children(TestSkills.RIGHT));
        assertEquals(List.of(TestSkills.LEFT, TestSkills.RIGHT, TestSkills.OTHER), tree.children(TestSkills.ROOT));
        assertTrue(tree.children(TestSkills.JOIN).isEmpty());
        assertFalse(TestSkills.ARCHETYPES.children(TestSkills.TOTEM).contains(TestSkills.MENDING), "touched, not a parent");
    }

    @Test
    void abilitiesWithOneComboAreRivals() {
        var tree = TestSkills.FORKED;
        assertEquals(List.of(TestSkills.RIGHT), tree.rivals(TestSkills.LEFT));
        assertEquals(List.of(TestSkills.LEFT), tree.rivals(TestSkills.RIGHT));
        assertTrue(tree.rivals(TestSkills.OTHER).isEmpty());
        assertTrue(tree.rivals(TestSkills.ROOT).isEmpty(), "not an ability");
    }

    @Test
    void aChangeRivalsTheOtherChangeButNotItsAbility() {
        var tree = TestSkills.ARCHETYPES;
        assertEquals(List.of(TestSkills.TAUNT), tree.rivals(TestSkills.MENDING));
        assertEquals(List.of(TestSkills.MENDING), tree.rivals(TestSkills.TAUNT));
        assertTrue(tree.rivals(TestSkills.TOTEM).isEmpty());
    }

    @Test
    void openAsksForParentAbilityRivalAndGate() {
        var tree = TestSkills.ARCHETYPES;
        var owned = new ArrayList<SkillNode>();
        assertTrue(tree.open(TestSkills.DASH, owned));
        assertEquals(Optional.of(new Shut.Needs(List.of(TestSkills.DEVOTION), false)), tree.shut(TestSkills.MENDING, owned));

        owned.addAll(List.of(TestSkills.DASH, TestSkills.DEVOTION));
        assertEquals(Optional.of(new Shut.Ability(TestSkills.TOTEM)), tree.shut(TestSkills.MENDING, owned));
        owned.add(TestSkills.TOTEM);
        assertTrue(tree.open(TestSkills.MENDING, owned));
        assertTrue(tree.open(TestSkills.TAUNT, owned));

        owned.add(TestSkills.MENDING);
        assertEquals(Optional.of(new Shut.Rival(TestSkills.MENDING)), tree.shut(TestSkills.TAUNT, owned));
        owned.add(TestSkills.LASTING);
        assertEquals(Optional.of(new Shut.Gate(TestSkills.WARDEN, 3, 4)), tree.shut(TestSkills.TWIN, owned));
        owned.add(TestSkills.STURDY);
        assertTrue(tree.open(TestSkills.TWIN, owned));
    }

    @Test
    void theCounterCountsOnlyItsArchetype() {
        var tree = TestSkills.ARCHETYPES;
        var owned = List.of(TestSkills.DASH, TestSkills.TOTEM, TestSkills.DEVOTION, TestSkills.LASTING, TestSkills.TAUNT);
        assertEquals(2, tree.counter(TestSkills.WARDEN, owned));
        assertEquals(1, tree.counter(TestSkills.BULWARK, owned));
        assertEquals(List.of(TestSkills.WARDEN, TestSkills.BULWARK), tree.archetypes());
        assertEquals(4, tree.gate(TestSkills.TWIN));
        assertEquals(0, tree.gate(TestSkills.DEVOTION));
    }

    @Test
    void layoutKeepsTheCellsSkillsWereGiven() {
        for (var cell : TestSkills.ARCHETYPES.layout())
            assertEquals(cell.node().spot(), new SkillNode.Spot(cell.col(), cell.row()), cell.node().id());
    }

    @Test
    void aTreeWithOnlySomeCellsIsRefused() {
        var loose = stat("loose", Need.none());
        assertThrows(IllegalArgumentException.class, () -> SkillTree.build(HeroClass.ARCHER, TestSkills.DASH, loose));
    }

    @Test
    void aTouchedAbilityMustBeListedBefore() {
        assertThrows(IllegalArgumentException.class, () -> SkillTree.build(HeroClass.ARCHER, TestSkills.DASH,
            TestSkills.DEVOTION, TestSkills.LASTING, TestSkills.TOTEM));
    }

    @Test
    void aNodeMustSuitItsKind() {
        assertThrows(IllegalArgumentException.class,
            () -> SkillNode.builder("x", SkillKind.STAT).build(), "no cell");
        assertThrows(IllegalArgumentException.class,
            () -> SkillNode.builder("x", SkillKind.ABILITY).at(0, 0).build(), "binds nothing");
        assertThrows(IllegalArgumentException.class,
            () -> SkillNode.builder("x", SkillKind.CHANGE).at(0, 0).casts("RRR", Abilities.DASH).build(), "changes nothing");
        assertThrows(IllegalArgumentException.class,
            () -> SkillNode.builder("x", SkillKind.MILESTONE).at(0, 0).build(), "gate without an archetype");
        assertThrows(IllegalArgumentException.class,
            () -> SkillNode.builder("x", SkillKind.UPGRADE).touches(TestSkills.MENDING), "a change is not an ability");
    }

    @Test
    void anyChildSitsBelowItsDeepestParent() {
        var cells = SkillTrees.of(HeroClass.ARCHER).layout();
        var byNode = new java.util.HashMap<SkillNode, SkillTree.Cell>();
        for (var c : cells) byNode.put(c.node(), c);
        assertEquals(2, byNode.get(ArcherSkills.TOTEM_MASTERY).row());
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
        var afterB = stat("after-b", Need.all(b));
        var both = stat("both", Need.all(afterA, afterB));
        assertThrows(IllegalArgumentException.class, () -> SkillTree.build(HeroClass.ARCHER, a, b, afterA, afterB, both));
        var join = stat("join", Need.any(a, b));
        var needsJoinAndC = stat("ok", Need.all(join, c));
        assertDoesNotThrow(() -> SkillTree.build(HeroClass.ARCHER, a, b, c, join, needsJoinAndC));
    }

    /**
     * A skill below {@code a}, however far, binds the combo over it; to {@code b} it is a rival like {@code a} is.
     */
    @Test
    void aSkillIsNoRivalOfWhatItNeeds() {
        var a = ability("a", "RRR", Need.none());
        var b = ability("b", "RRR", Need.none());
        var afterA = stat("after-a", Need.all(a));
        var over = ability("over", "RRR", Need.all(afterA));
        var tree = SkillTree.build(HeroClass.ARCHER, a, b, afterA, over);
        assertEquals(List.of(b), tree.rivals(a));
        assertEquals(List.of(a, over), tree.rivals(b));
        assertEquals(List.of(b), tree.rivals(over));
    }

    /**
     * Reached through {@code c}, the skill does not need {@code a}, so the two would clash.
     */
    @Test
    void aSkillRivalsAParentItCouldDoWithout() {
        var a = ability("a", "RRR", Need.none());
        var c = ability("c", "RLL", Need.none());
        var either = ability("either", "RRR", Need.any(a, c));
        var tree = SkillTree.build(HeroClass.ARCHER, a, c, either);
        assertEquals(List.of(a), tree.rivals(either));
    }

    @Test
    void aTouchedAbilityCountsAmongWhatASkillForces() {
        var rival = SkillNode.builder("rival", SkillKind.ABILITY).at(3, 1).below(TestSkills.DASH)
            .casts("RRL", Abilities.LIGHT_BEAM).build();
        var stuck = SkillNode.builder("stuck", SkillKind.UPGRADE).at(3, 2).below(rival).touches(TestSkills.TOTEM).build();
        assertThrows(IllegalArgumentException.class,
            () -> SkillTree.build(HeroClass.ARCHER, TestSkills.DASH, TestSkills.TOTEM, rival, stuck));
    }

    @Test
    void anyOfNothingIsRefused() {
        assertThrows(IllegalArgumentException.class, Need::any);
    }

    @Test
    void theNextGateIsTheFirstStillAboveTheCounter() {
        var tree = PlannedPaladin.tree();
        var warden = PlannedPaladin.WARDEN;
        var owned = new java.util.ArrayList<SkillNode>();
        assertEquals(java.util.OptionalInt.of(4), tree.nextGate(warden, owned));

        for (var id : new String[]{"devotion", "lasting-totem", "sturdy-totem", "totem-power"})
            owned.add(tree.require(id));
        assertEquals(java.util.OptionalInt.of(7), tree.nextGate(warden, owned));

        for (var id : new String[]{"mending-totem", "twin-domes", "overflow"}) owned.add(tree.require(id));
        assertEquals(java.util.OptionalInt.empty(), tree.nextGate(warden, owned));
    }
}
