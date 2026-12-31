package io.github.asdru22.fridium.inventory;

import io.github.asdru22.fridium.content.items.TestItems;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.MeleeAttackComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Hero;
import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.components.ability.SkillsComponent;
import io.github.asdru22.fridium.content.skills.SkillTrees;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.components.combat.PerksComponent;
import io.github.asdru22.fridium.content.enchantments.EnchantmentDef;
import io.github.asdru22.fridium.content.enchantments.Enchantments;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.items.Enchant;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.items.ItemType;
import io.github.asdru22.fridium.content.progression.LevelCurve;
import io.github.asdru22.fridium.progression.LevelRewards;
import io.github.asdru22.fridium.server.start.HeroPreset;
import io.github.asdru22.fridium.server.start.SkillPick;
import io.github.asdru22.fridium.server.save.HeroSheetData;
import io.github.asdru22.fridium.server.save.SavedItem;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(TestItems.class)
class InventoryComponentTest {
    /**
     * A kit of this test's own, so tuning the launch presets does not break it. A paladin wears the sword and carries
     * the spear and the bow; an archer wears the bow.
     */
    private static final HeroPreset KIT = new HeroPreset(LevelCurve.MAX_LEVEL, 0, 0, SkillPick.NONE, 0,
        Stream.of(TestItems.BOW, TestItems.SWORD, TestItems.SPEAR, TestItems.HELMET,
            TestItems.CHESTPLATE, TestItems.BOOTS, TestItems.AMULET).map(ItemInstance::plain).toList(),
        List.of());

    private static InventoryComponent kit(HeroClass hero) {
        var inventory = KIT.startFor(hero).newInventory();
        if (hero == HeroClass.PALADIN) inventory.store(ItemInstance.plain(TestItems.BOW));
        return inventory;
    }

    private static int bagCellOf(InventoryComponent inventory, ItemDef wanted) {
        for (int i = 0; i < InventoryComponent.BAG; i++) {
            if (inventory.get(i).filter(item -> item.def() == wanted).isPresent()) return i;
        }
        return -1;
    }

    @Test
    void starterEquipsUsableItemsAndBagsTheRest() {
        var paladin = kit(HeroClass.PALADIN);
        assertSame(TestItems.SWORD, paladin.equipped(EquipSlot.WEAPON).orElseThrow().def());
        assertSame(TestItems.AMULET, paladin.equipped(EquipSlot.ARTEFACT_1).orElseThrow().def());
        assertSame(TestItems.HELMET, paladin.equipped(EquipSlot.HELMET).orElseThrow().def());
        assertTrue(bagCellOf(paladin, TestItems.SPEAR) >= 0);
        assertTrue(bagCellOf(paladin, TestItems.BOW) >= 0);
    }

    @Test
    void paladinCannotEquipBow() {
        var paladin = kit(HeroClass.PALADIN);
        int bow = bagCellOf(paladin, TestItems.BOW);
        assertFalse(paladin.canMove(bow, InventoryComponent.slotCell(EquipSlot.WEAPON)));
        assertFalse(paladin.move(bow, InventoryComponent.slotCell(EquipSlot.WEAPON)));
        assertSame(TestItems.SWORD, paladin.equipped(EquipSlot.WEAPON).orElseThrow().def());
    }

    @Test
    void itemOnlyFitsItsOwnSlot() {
        var paladin = kit(HeroClass.PALADIN);
        int spear = bagCellOf(paladin, TestItems.SPEAR);
        assertFalse(paladin.canMove(spear, InventoryComponent.slotCell(EquipSlot.HELMET)));
        // Swapping the equipped sword with a bag item that cannot go in its slot is refused too.
        int helmetSlot = InventoryComponent.slotCell(EquipSlot.HELMET);
        assertFalse(paladin.canMove(InventoryComponent.slotCell(EquipSlot.WEAPON), helmetSlot));
    }

    @Test
    void swappingWeaponMovesStats() {
        var paladin = kit(HeroClass.PALADIN);
        var stats = new StatsComponent();
        stats.setEquipment(paladin.loadout());
        assertEquals(1.5, stats.value(Stat.RANGE), 1e-9);
        int spear = bagCellOf(paladin, TestItems.SPEAR);
        assertTrue(paladin.move(spear, InventoryComponent.slotCell(EquipSlot.WEAPON)));
        stats.setEquipment(paladin.loadout());
        assertEquals(3, stats.value(Stat.RANGE), 1e-9);
        assertSame(TestItems.SPEAR, paladin.meleeWeapon().orElseThrow());
        assertSame(TestItems.SWORD, paladin.get(spear).orElseThrow().def());
    }

    @Test
    void unequippingIntoBagRemovesStats() {
        var paladin = kit(HeroClass.PALADIN);
        var stats = new StatsComponent();
        stats.setEquipment(paladin.loadout());
        assertTrue(paladin.move(InventoryComponent.slotCell(EquipSlot.WEAPON), paladin.firstFree()));
        stats.setEquipment(paladin.loadout());
        assertEquals(0, stats.value(Stat.RANGE), 1e-9);
        assertTrue(paladin.meleeWeapon().isEmpty());
    }

    @Test
    void aBowIsARangedWeaponNotAMeleeOne() {
        var archer = kit(HeroClass.ARCHER);
        assertSame(TestItems.BOW, archer.rangedWeapon().orElseThrow());
        assertTrue(archer.meleeWeapon().isEmpty());
        assertTrue(kit(HeroClass.PALADIN).rangedWeapon().isEmpty(), "a sword does not shoot");
    }

    @Test
    void liftedWornItemCountsForNothing() {
        var paladin = kit(HeroClass.PALADIN);
        var skills = new SkillsComponent(SkillTrees.of(HeroClass.PALADIN), 0);
        double worn = Hero.stats(Heroes.PALADIN.stats(), skills, paladin).value(Stat.MAX_HEALTH);
        int chest = InventoryComponent.slotCell(EquipSlot.CHESTPLATE);

        assertEquals(worn - 25, Hero.stats(Heroes.PALADIN.stats(), skills, paladin, chest).value(Stat.MAX_HEALTH), 1e-9);
        // Lifting a bag item changes nothing, and nothing moves in the inventory itself.
        assertEquals(worn, Hero.stats(Heroes.PALADIN.stats(), skills, paladin, bagCellOf(paladin, TestItems.SPEAR))
            .value(Stat.MAX_HEALTH), 1e-9);
        assertSame(TestItems.CHESTPLATE, paladin.equipped(EquipSlot.CHESTPLATE).orElseThrow().def());
    }

    @Test
    void heroFollowsEquipmentChanges() {
        var world = new World();
        var inventory = kit(HeroClass.PALADIN);
        var skills = new SkillsComponent(SkillTrees.of(HeroClass.PALADIN), 0);
        var hero = Hero.spawn(world, Heroes.PALADIN, 1, 1, skills, inventory);
        var health = hero.getComponent(HealthComponent.class).orElseThrow();
        double before = health.max();

        // Taking the chestplate off lowers the maximum health; equipping the spear changes the melee weapon.
        assertTrue(inventory.move(InventoryComponent.slotCell(EquipSlot.CHESTPLATE), inventory.firstFree()));
        int spear = bagCellOf(inventory, TestItems.SPEAR);
        assertTrue(inventory.move(spear, InventoryComponent.slotCell(EquipSlot.WEAPON)));
        Hero.equipmentChanged(hero);

        assertEquals(before - 25, health.max(), 1e-9);
        assertSame(TestItems.SPEAR, hero.getComponent(MeleeAttackComponent.class).orElseThrow().weapon);
    }

    private static Entity paladin(World world, InventoryComponent inventory) {
        return Hero.spawn(world, Heroes.PALADIN, 1, 1, new SkillsComponent(SkillTrees.of(HeroClass.PALADIN), 0),
            inventory);
    }

    @Test
    void enchantingAWornChestplateRaisesDefenseAtOnce() {
        var inventory = kit(HeroClass.PALADIN);
        var hero = paladin(new World(), inventory);
        var stats = hero.getComponent(StatsComponent.class).orElseThrow();
        double before = stats.value(Stat.DEFENSE);

        assertTrue(inventory.enchant(InventoryComponent.slotCell(EquipSlot.CHESTPLATE), new Enchant(Enchantments.PROTECTION, 2)));
        Hero.equipmentChanged(hero);

        assertEquals(before + 10, stats.value(Stat.DEFENSE), 1e-9);
        assertEquals(2, inventory.equipped(EquipSlot.CHESTPLATE).orElseThrow().level(Enchantments.PROTECTION));
    }

    @Test
    void enchantingABagItemCountsOnlyOnceWorn() {
        var inventory = kit(HeroClass.PALADIN);
        var hero = paladin(new World(), inventory);
        var perks = hero.getComponent(PerksComponent.class).orElseThrow();
        int spear = bagCellOf(inventory, TestItems.SPEAR);

        assertTrue(inventory.enchant(spear, new Enchant(Enchantments.LEECH, 1)));
        Hero.equipmentChanged(hero);
        assertTrue(perks.all().isEmpty());

        assertTrue(inventory.move(spear, InventoryComponent.slotCell(EquipSlot.WEAPON)));
        Hero.equipmentChanged(hero);
        assertEquals(1, perks.all().size());
    }

    @Test
    void enchantingWornItemGivesPerks() {
        var inventory = kit(HeroClass.PALADIN);
        var hero = paladin(new World(), inventory);
        assertTrue(hero.getComponent(PerksComponent.class).orElseThrow().all().isEmpty());

        assertTrue(inventory.enchant(InventoryComponent.slotCell(EquipSlot.WEAPON), new Enchant(Enchantments.LEECH, 1)));
        Hero.equipmentChanged(hero);

        assertEquals(1, hero.getComponent(PerksComponent.class).orElseThrow().all().size());
    }

    @Test
    void enchantingRefusesEmptyCellsAndFullOrIncompatibleItems() {
        var inventory = kit(HeroClass.PALADIN);
        int chest = InventoryComponent.slotCell(EquipSlot.CHESTPLATE);
        assertFalse(inventory.enchant(inventory.firstFree(), new Enchant(Enchantments.GROWTH, 1)));

        assertTrue(inventory.enchant(chest, new Enchant(Enchantments.PROTECTION, 1)));
        var before = inventory.get(chest).orElseThrow();
        assertFalse(inventory.enchant(chest, new Enchant(Enchantments.THORNS, 1)));
        assertSame(before, inventory.get(chest).orElseThrow());

        assertTrue(inventory.enchant(chest, new Enchant(Enchantments.GROWTH, 1)));
        assertFalse(inventory.enchant(chest, new Enchant(Enchantments.LEECH, 1)), "weapons only");
        assertTrue(inventory.enchant(chest, new Enchant(Enchantments.LAST_STAND, 1)));
        assertFalse(inventory.enchant(chest, new Enchant(new EnchantmentDef("test_fourth", 1,
            Set.of(ItemType.CHESTPLATE), 30, (level, item) -> List.of(), (level, item) -> List.of()), 1)));
        assertEquals(3, inventory.get(chest).orElseThrow().enchants().size());
    }

    @Test
    void syncRoundTrips() {
        var server = kit(HeroClass.ARCHER);
        var client = new InventoryComponent(HeroClass.ARCHER);
        client.sync(server.data());
        for (int i = 0; i < InventoryComponent.CELLS; i++) assertEquals(server.get(i), client.get(i));
        assertSame(TestItems.BOW, client.equipped(EquipSlot.WEAPON).orElseThrow().def());
    }

    private static final int ARTEFACT_1 = InventoryComponent.slotCell(EquipSlot.ARTEFACT_1);
    private static final int ARTEFACT_2 = InventoryComponent.slotCell(EquipSlot.ARTEFACT_2);
    private static final int SLOT_2_LEVEL = LevelRewards.levelOf(LevelRewards.Reward.ARTEFACT_SLOT_2);

    @Test
    void theSameArtefactIsNeverWornTwice() {
        var paladin = kit(HeroClass.PALADIN);
        assertTrue(paladin.store(ItemInstance.plain(TestItems.AMULET)));
        int second = bagCellOf(paladin, TestItems.AMULET);
        assertFalse(paladin.canMove(second, ARTEFACT_2));
        assertFalse(paladin.move(second, ARTEFACT_2));
        assertTrue(paladin.equipped(EquipSlot.ARTEFACT_2).isEmpty());

        // Another artefact goes in, and the two slots may swap what they hold.
        assertTrue(paladin.store(ItemInstance.plain(TestItems.ORB)));
        assertTrue(paladin.move(bagCellOf(paladin, TestItems.ORB), ARTEFACT_2));
        assertTrue(paladin.move(ARTEFACT_1, ARTEFACT_2));
        assertSame(TestItems.AMULET, paladin.equipped(EquipSlot.ARTEFACT_2).orElseThrow().def());
        assertSame(TestItems.ORB, paladin.equipped(EquipSlot.ARTEFACT_1).orElseThrow().def());
        // A swap that would put the same one in both is refused too.
        assertFalse(paladin.canMove(second, ARTEFACT_1));
    }

    @Test
    void theSecondArtefactSlotOpensAtItsLevel() {
        var paladin = kit(HeroClass.PALADIN);
        assertTrue(paladin.store(ItemInstance.plain(TestItems.ORB)));
        int orb = bagCellOf(paladin, TestItems.ORB);
        assertTrue(paladin.canMove(orb, ARTEFACT_2), "it fits; only the level is short");
        assertFalse(paladin.levelAllows(orb, ARTEFACT_2, SLOT_2_LEVEL - 1));
        assertTrue(paladin.levelAllows(orb, ARTEFACT_2, SLOT_2_LEVEL));
        assertTrue(paladin.levelAllows(orb, ARTEFACT_1, SLOT_2_LEVEL - 1), "the first slot is always open");
    }

    @Test
    void wearingFromTheBagPicksAnEmptyOpenSlot() {
        var paladin = kit(HeroClass.PALADIN);
        assertTrue(paladin.store(ItemInstance.plain(TestItems.ORB)));
        int orb = bagCellOf(paladin, TestItems.ORB);
        assertEquals(ARTEFACT_2, paladin.wearCell(orb, SLOT_2_LEVEL));
        assertEquals(ARTEFACT_1, paladin.wearCell(orb, SLOT_2_LEVEL - 1), "below the level it swaps with the first");
    }

    @Test
    void aSavedWornArtefactLoadsIntoItsSlot() {
        var data = new HeroSheetData();
        data.hero = HeroClass.PALADIN;
        data.worn = new SavedItem[]{SavedItem.of(ItemInstance.plain(TestItems.AMULET), EquipSlot.ARTEFACT_2)};
        var inventory = data.toStart().newInventory();
        assertSame(TestItems.AMULET, inventory.equipped(EquipSlot.ARTEFACT_2).orElseThrow().def());
        assertTrue(inventory.equipped(EquipSlot.ARTEFACT_1).isEmpty());
    }
}
