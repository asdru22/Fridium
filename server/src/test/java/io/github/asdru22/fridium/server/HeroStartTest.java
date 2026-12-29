package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.content.items.TestItems;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.content.progression.LevelCurve;
import io.github.asdru22.fridium.content.skills.ArcherSkills;
import io.github.asdru22.fridium.content.skills.PaladinSkills;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.progression.LevelRewards;
import io.github.asdru22.fridium.components.ability.SkillsComponent;
import io.github.asdru22.fridium.content.skills.SkillKind;
import io.github.asdru22.fridium.content.skills.SkillNode;
import io.github.asdru22.fridium.content.skills.SkillTrees;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.server.start.HeroPreset;
import io.github.asdru22.fridium.server.start.HeroStart;
import io.github.asdru22.fridium.server.start.Presets;
import io.github.asdru22.fridium.server.start.SkillPick;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(TestItems.class)
class HeroStartTest {
    private static HeroStart start(HeroClass hero, Map<EquipSlot, ItemInstance> worn, SkillPick skills) {
        return new HeroStart(hero, 5, 0, 0, skills, 0, worn, List.of());
    }

    @Test
    void theSheetKeepsEveryPartOfTheStart() {
        var node = SkillTrees.of(HeroClass.PALADIN).nodes().iterator().next();
        var helmet = ItemInstance.plain(TestItems.HELMET);
        var spear = ItemInstance.plain(TestItems.SPEAR);
        var sheet = HeroSheet.of(new HeroStart(HeroClass.PALADIN, 4, 7, 90, SkillPick.of(node), 3,
            Map.of(EquipSlot.HELMET, helmet),
            List.of(spear)));
        assertEquals(HeroClass.PALADIN, sheet.kind());
        assertEquals(4, sheet.progress().level());
        assertEquals(7, sheet.progress().xp());
        assertEquals(90, sheet.progress().coins());
        assertArrayEquals(new String[]{node.id()}, sheet.skills().unlockedIds());
        assertEquals(3, sheet.skills().points());
        assertEquals(Optional.of(helmet), sheet.inventory().equipped(EquipSlot.HELMET));
        assertEquals(Optional.of(spear), sheet.inventory().get(0));
    }

    @Test
    void anItemThatCannotBeWornIsRefused() {
        var bow = ItemInstance.plain(TestItems.BOW);
        assertThrows(IllegalArgumentException.class,
            () -> HeroSheet.of(start(HeroClass.PALADIN, Map.of(EquipSlot.WEAPON, bow), SkillPick.NONE)));
        var helmet = ItemInstance.plain(TestItems.HELMET);
        assertThrows(IllegalArgumentException.class,
            () -> HeroSheet.of(start(HeroClass.PALADIN, Map.of(EquipSlot.BOOTS, helmet), SkillPick.NONE)));
    }

    @Test
    void anotherClassSkillIsRefused() {
        var own = SkillTrees.of(HeroClass.PALADIN);
        var foreign = SkillTrees.of(HeroClass.ARCHER).nodes().stream()
            .filter(n -> !own.contains(n)).findFirst().orElseThrow();
        assertThrows(IllegalArgumentException.class,
            () -> HeroSheet.of(start(HeroClass.PALADIN, Map.of(), SkillPick.of(foreign))));
    }

    @Test
    void basicGivesOneWornWeaponAndNothingElse() {
        for (var heroClass : HeroClass.values()) {
            var sheet = HeroSheet.of(HeroStart.basic(heroClass));
            var inventory = sheet.inventory();
            assertTrue(inventory.equipped(EquipSlot.WEAPON).isPresent(), heroClass + " has a weapon");
            for (int i = 0; i < InventoryComponent.CELLS; i++)
                if (i != InventoryComponent.slotCell(EquipSlot.WEAPON)) assertTrue(inventory.get(i).isEmpty(), "cell " + i);
            assertEquals(0, sheet.skills().points());
            assertEquals(0, sheet.progress().level());
        }
    }

    @Test
    void maxedGivesAUsableWeaponItsBagItemsAndEverySkill() {
        for (var heroClass : HeroClass.values()) {
            var sheet = HeroSheet.of(Presets.MAXED.startFor(heroClass));
            var inventory = sheet.inventory();
            assertTrue(inventory.equipped(EquipSlot.WEAPON).isPresent(), heroClass + " has a weapon");
            assertTrue(Heroes.of(heroClass).canUse(inventory.equipped(EquipSlot.WEAPON).orElseThrow().def().type()));
            // The rest of the kit waits in the bag, the same for every class.
            for (int i = 0; i < Presets.MAXED.bag().size(); i++)
                assertEquals(Optional.of(Presets.MAXED.bag().get(i)), inventory.get(i), "cell " + i);
            // Every skill, except where a rival (same combo) was taken instead, and what hangs below that one.
            var nodes = SkillTrees.of(heroClass).nodes();
            var owned = nodes.stream().filter(sheet.skills()::has).toList();
            for (var node : nodes)
                assertTrue(owned.contains(node) ^ lockedOut(sheet.skills(), owned, node), node.id());
            assertEquals(Presets.MAXED.skillPoints(), sheet.skills().points());
            assertEquals(Presets.MAXED.level(), sheet.progress().level());
        }
    }

    /**
     * Whether a rival in {@code owned} keeps {@code node}, or a skill it needs, from being unlocked.
     */
    private static boolean lockedOut(SkillsComponent skills, List<SkillNode> owned, SkillNode node) {
        return skills.lockedBy(node).isPresent() || !node.requires().met(owned)
            && node.requires().parents().stream().anyMatch(parent -> lockedOut(skills, owned, parent));
    }

    @Test
    void everyPresetSuitsEveryHeroAtItsLevel() {
        Presets.all().forEach((name, preset) -> {
            for (var heroClass : HeroClass.values()) {
                var inventory = HeroSheet.of(preset.startFor(heroClass)).inventory();
                assertTrue(inventory.equipped(EquipSlot.WEAPON).isPresent(), name + " " + heroClass);
                for (var slot : EquipSlot.values()) {
                    inventory.equipped(slot).ifPresent(item ->
                        assertTrue(slot.open(preset.level()), name + " " + item.def().id()));
                }
            }
        });
    }

    @Test
    void anArchetypePresetGivesItsHeroThePureBuildAndOtherHeroesThePoints() {
        purelyBuilds(Presets.VANGUARD, HeroClass.PALADIN, PaladinSkills.FALLEN_STAR);
        purelyBuilds(Presets.WARDEN, HeroClass.PALADIN, PaladinSkills.SANCTUARY);
        purelyBuilds(Presets.BULWARK, HeroClass.PALADIN, PaladinSkills.BASTION);
        purelyBuilds(Presets.TRAPPER, HeroClass.ARCHER, ArcherSkills.DETONATION);
        purelyBuilds(Presets.SKIRMISHER, HeroClass.ARCHER, ArcherSkills.RECALL);
        purelyBuilds(Presets.DEADEYE, HeroClass.ARCHER, ArcherSkills.ETERNAL_LIGHT);
    }

    /**
     * Whether {@code preset} takes {@code hero} down to {@code last}, the final form of an archetype, with all its
     * abilities and nothing of other archetypes, and leaves any other hero its points.
     */
    private static void purelyBuilds(HeroPreset preset, HeroClass hero, SkillNode last) {
        int points = SkillTrees.START_POINTS + LevelRewards.skillPoints(LevelCurve.MAX_LEVEL);
        var tree = SkillTrees.of(hero).nodes();
        var skills = HeroSheet.of(preset.startFor(hero)).skills();
        var owned = tree.stream().filter(skills::has).toList();
        assertTrue(skills.has(last), last.id());
        for (var node : tree)
            if (node.kind() == SkillKind.ABILITY) assertTrue(skills.has(node), node.id());
        assertTrue(owned.stream().allMatch(n -> n.archetype() == null || n.archetype().equals(last.archetype())),
            last.id() + " is a pure build");
        assertEquals(points, owned.stream().mapToInt(SkillNode::cost).sum() + skills.points(), last.id());
        // Nothing else of its region is still affordable.
        assertTrue(tree.stream().filter(n -> last.archetype().equals(n.archetype())).noneMatch(skills::canUnlock),
            last.id());

        for (var other : HeroClass.values()) {
            if (other == hero) continue;
            var none = HeroSheet.of(preset.startFor(other)).skills();
            assertArrayEquals(new String[0], none.unlockedIds());
            assertEquals(points, none.points());
        }
    }

    @Test
    void anUnknownPresetNameListsTheKnownOnes() {
        var error = assertThrows(IllegalArgumentException.class, () -> Presets.get("godly"));
        assertTrue(error.getMessage().contains("maxed, mid_game, rich"), error.getMessage());
    }

    @Test
    void presetsGiveItemsOfTheLevelTheirPartOfARunWouldAndAFreshHeroOfTheFirst() {
        for (var hero : HeroClass.values()) {
            assertEquals(1, HeroStart.basicWeapon(hero).level());
            Presets.all().forEach((name, preset) -> {
                int level = switch (name) {
                    case "rich" -> 1;
                    case "mid_game" -> 6;
                    default -> 20;
                };
                var start = preset.startFor(hero);
                var worn = HeroSheet.of(start).inventory();
                assertEquals(level, worn.get(InventoryComponent.slotCell(EquipSlot.WEAPON)).orElseThrow().level(), name);
                for (var item : preset.bag()) assertEquals(level, item.level(), name);
            });
        }
    }
}
