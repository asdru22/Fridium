package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.content.items.ArcherWeapons;
import io.github.asdru22.fridium.content.items.Helmets;
import io.github.asdru22.fridium.content.items.WarriorWeapons;
import io.github.asdru22.fridium.content.skills.SkillTrees;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.launch.Presets;
import io.github.asdru22.fridium.net.HeroClass;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HeroStartTest {
    private static HeroStart start(HeroClass hero, List<ItemInstance> worn, SkillPick skills) {
        return new HeroStart(hero, 5, 0, 0, skills, 0, worn, List.of());
    }

    @Test
    void theSheetKeepsEveryPartOfTheStart() {
        var node = SkillTrees.of(HeroClass.WARRIOR).nodes().iterator().next();
        var helmet = ItemInstance.plain(Helmets.IRON_HELMET);
        var spear = ItemInstance.plain(WarriorWeapons.SPEAR);
        var sheet = HeroSheet.of(new HeroStart(HeroClass.WARRIOR, 4, 7, 90, SkillPick.of(node), 3, List.of(helmet),
            List.of(spear)));
        assertEquals(HeroClass.WARRIOR, sheet.kind());
        assertEquals(4, sheet.progress().level());
        assertEquals(7, sheet.progress().xp());
        assertEquals(90, sheet.progress().coins());
        assertArrayEquals(new String[]{node.id()}, sheet.skills().unlockedIds());
        assertEquals(3, sheet.skills().points());
        assertEquals(helmet, sheet.inventory().equipped(EquipSlot.HELMET));
        assertEquals(spear, sheet.inventory().get(0));
    }

    @Test
    void anItemThatCannotBeWornIsRefused() {
        var bow = ItemInstance.plain(ArcherWeapons.BOW);
        assertThrows(IllegalArgumentException.class,
            () -> HeroSheet.of(start(HeroClass.WARRIOR, List.of(bow), SkillPick.NONE)));
        // The second helmet has no slot left.
        var helmet = ItemInstance.plain(Helmets.IRON_HELMET);
        assertThrows(IllegalArgumentException.class,
            () -> HeroSheet.of(start(HeroClass.WARRIOR, List.of(helmet, helmet), SkillPick.NONE)));
    }

    @Test
    void anotherClassSkillIsRefused() {
        var own = SkillTrees.of(HeroClass.WARRIOR);
        var foreign = SkillTrees.of(HeroClass.ARCHER).nodes().stream()
            .filter(n -> own.get(n.id()) != n).findFirst().orElseThrow();
        assertThrows(IllegalArgumentException.class,
            () -> HeroSheet.of(start(HeroClass.WARRIOR, List.of(), SkillPick.of(foreign))));
    }

    @Test
    void basicGivesOneWornWeaponAndNothingElse() {
        for (var heroClass : HeroClass.values()) {
            var sheet = HeroSheet.of(HeroStart.basic(heroClass));
            var inventory = sheet.inventory();
            assertNotNull(inventory.equipped(EquipSlot.WEAPON), heroClass + " has a weapon");
            for (int i = 0; i < InventoryComponent.CELLS; i++)
                if (i != InventoryComponent.slotCell(EquipSlot.WEAPON)) assertNull(inventory.get(i), "cell " + i);
            assertEquals(0, sheet.skills().points());
            assertEquals(0, sheet.progress().level());
        }
    }

    @Test
    void maxedGivesAUsableWeaponItsBagItemsAndEverySkill() {
        for (var heroClass : HeroClass.values()) {
            var sheet = HeroSheet.of(Presets.MAXED.startFor(heroClass));
            var inventory = sheet.inventory();
            assertNotNull(inventory.equipped(EquipSlot.WEAPON), heroClass + " has a weapon");
            assertTrue(Heroes.of(heroClass).canUse(inventory.equipped(EquipSlot.WEAPON).def().type()));
            // The rest of the kit waits in the bag, the same for every class.
            for (int i = 0; i < Presets.MAXED.bag().size(); i++)
                assertEquals(Presets.MAXED.bag().get(i), inventory.get(i), "cell " + i);
            // Every skill, except where a rival (same combo) was taken instead.
            for (var node : SkillTrees.of(heroClass).nodes())
                assertTrue(sheet.skills().has(node) ^ sheet.skills().lockedBy(node) != null, node.id());
            assertEquals(Presets.MAXED.skillPoints(), sheet.skills().points());
            assertEquals(Presets.MAXED.level(), sheet.progress().level());
        }
    }

    @Test
    void everyPresetSuitsEveryHeroAtItsLevel() {
        Presets.all().forEach((name, preset) -> {
            for (var heroClass : HeroClass.values()) {
                var inventory = HeroSheet.of(preset.startFor(heroClass)).inventory();
                assertNotNull(inventory.equipped(EquipSlot.WEAPON), name + " " + heroClass);
                for (var slot : EquipSlot.values()) {
                    var item = inventory.equipped(slot);
                    if (item != null) assertTrue(item.def().level() <= preset.level(), name + " " + item.def().id());
                }
            }
        });
    }

    @Test
    void anUnknownPresetNameListsTheKnownOnes() {
        var error = assertThrows(IllegalArgumentException.class, () -> Presets.get("godly"));
        assertTrue(error.getMessage().contains("maxed, mid_game, rich"), error.getMessage());
    }
}
